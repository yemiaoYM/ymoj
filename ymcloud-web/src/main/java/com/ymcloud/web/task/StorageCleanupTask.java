package com.ymcloud.web.task;

import com.ymcloud.core.storage.factory.StorageFactory;
import com.ymcloud.core.web.dao.FileEntityService;
import com.ymcloud.core.web.dao.FileUploadSessionEntityService;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.entity.FileUploadSession;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.web.service.file.FileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 定时回收超时分片上传会话与超过保留期仍未绑定业务的正文草稿
 */
@Slf4j
@Component
public class StorageCleanupTask {

    private static final int BATCH_SIZE = 100;
    private static final long GRACE_HOURS = 24L;

    @Autowired
    private FileUploadSessionEntityService uploadSessions;

    @Autowired
    private FileEntityService files;

    @Autowired
    private FileService fileService;

    @Autowired
    private StorageFactory storageFactory;

    /**
     * 每小时执行一次超时分片中止与未绑定正文草稿回收
     */
    @Scheduled(fixedDelay = 3600_000L, initialDelay = 300_000L)
    public void cleanup() {
        cleanupExpiredSessions();
        cleanupUnboundDrafts();
    }

    /**
     * 清理超时未完成的分片上传会话并向对象存储发起中止释放孤儿分片
     */
    private void cleanupExpiredSessions() {
        List<FileUploadSession> expired = uploadSessions.lambdaQuery()
                .eq(FileUploadSession::getStatus, FileUploadSession.STATUS_UPLOADING)
                .lt(FileUploadSession::getExpireTime, LocalDateTime.now())
                .orderByAsc(FileUploadSession::getId)
                .last("LIMIT " + BATCH_SIZE)
                .list();
        for (FileUploadSession session : expired) {
            try {
                storageFactory.instance(session.getService())
                        .abortMultipartUpload(session.getObjectKey(), session.getS3UploadId());
                uploadSessions.lambdaUpdate()
                        .eq(FileUploadSession::getId, session.getId())
                        .eq(FileUploadSession::getStatus, FileUploadSession.STATUS_UPLOADING)
                        .set(FileUploadSession::getStatus, FileUploadSession.STATUS_ABORTED)
                        .update();
            } catch (RuntimeException e) {
                log.warn("清理超时分片上传会话失败 sessionId={} service={}", session.getId(), session.getService(), e);
            }
        }
    }

    /**
     * 清理超过保留期仍未绑定业务记录的正文草稿，并同步回收已无引用的物理对象
     */
    private void cleanupUnboundDrafts() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(GRACE_HOURS);
        List<FileInfo> drafts = files.lambdaQuery()
                .isNull(FileInfo::getBizId)
                .in(FileInfo::getBizType, List.of(FileBizType.PROBLEM, FileBizType.CONTEST, FileBizType.ANNOUNCEMENT))
                .lt(FileInfo::getCreatedTime, cutoff)
                .orderByAsc(FileInfo::getId)
                .last("LIMIT " + BATCH_SIZE)
                .list();
        if (drafts.isEmpty()) {
            return;
        }
        try {
            fileService.releaseInternal(drafts);
        } catch (RuntimeException e) {
            log.warn("清理未绑定正文草稿失败 count={}", drafts.size(), e);
        }
    }
}
