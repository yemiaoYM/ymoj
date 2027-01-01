package com.ymcloud.web.service.file.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.io.FileUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.exception.file.FileException;
import com.ymcloud.core.storage.client.StorageClient;
import com.ymcloud.core.storage.factory.StorageFactory;
import com.ymcloud.core.storage.model.UploadedPart;
import com.ymcloud.core.web.dao.FileEntityService;
import com.ymcloud.core.web.dao.FileUploadSessionEntityService;
import com.ymcloud.pojo.bo.FileUploadBO;
import com.ymcloud.pojo.bo.OpenedFile;
import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.entity.FileUploadSession;
import com.ymcloud.pojo.vo.admin.AdminFileVO;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;
import com.ymcloud.web.service.admin.FileAccessPolicy;
import com.ymcloud.web.service.file.FileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.servlet.MultipartProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-18
 * @Description: 文件上传去重、分片断点续传、受控读取及无引用对象安全清理实现
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {

    /**
     * 服务端统一分片大小：5 MiB，满足 S3 协议非末片最小限制并兼顾断点续传粒度
     */
    private static final int CHUNK_SIZE_BYTES = 5 * 1024 * 1024;

    /**
     * S3 分片上传允许的最大分片数
     */
    private static final int MAX_PARTS = 10000;

    /**
     * 分片上传会话默认有效期（小时）
     */
    private static final long SESSION_TTL_HOURS = 24L;

    /**
     * 零字节内容的固定 SHA-256 摘要
     */
    private static final String EMPTY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    @Autowired
    private MultipartProperties multipart;

    @Autowired
    private FileEntityService fileEntityService;

    @Autowired
    private FileUploadSessionEntityService uploadSessions;

    @Autowired
    private StorageFactory storageFactory;

    @Autowired
    private FileAccessPolicy access;

    @Autowired
    private TransactionTemplate transaction;

    /**
     * 根据主键获取逻辑文件
     * @param fileId 文件主键
     * @return 已存在的文件元数据
     */
    @Override
    public FileInfo getById(Long fileId) {
        FileInfo file = fileEntityService.getById(fileId);
        if (file == null) {
            throw new FileException("文件不存在", HttpStatus.NOT_FOUND);
        }
        return file;
    }

    /**
     * 校验可见性权限后流式打开物理对象
     * @param fileId 文件主键
     * @param contestId 可选的比赛访问上下文
     * @return 调用方负责关闭的文件句柄
     */
    @Override
    public OpenedFile open(Long fileId, Long contestId) {
        FileInfo file = getById(fileId);
        access.requireRead(file, contestId);
        return openDirect(file);
    }

    /**
     * 按已校验归属的文件记录直接打开对象流
     * @param file 已授权的逻辑文件记录
     * @return 调用方负责关闭的文件句柄
     */
    @Override
    public OpenedFile openDirect(FileInfo file) {
        String contentType = safeContentType(file.getFileType(), file.getOriginalName());
        InputStream stream = storageFactory.instance(file.getService()).openObject(file.getFileName());
        return new OpenedFile(file, contentType, stream);
    }

    /**
     * 校验删除策略与外部业务引用后删除逻辑文件，并在事务提交后清理已无任何记录引用的物理对象
     * @param fileIds 待删除的逻辑文件主键列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> fileIds) {
        List<Long> uniqueIds = fileIds.stream().filter(Objects::nonNull).distinct().toList();
        if (uniqueIds.isEmpty()) {
            throw new FileException("文件列表不能为空", HttpStatus.BAD_REQUEST);
        }
        List<FileInfo> files = fileEntityService.listByIds(uniqueIds);
        if (files.size() != uniqueIds.size()) {
            throw new FileException("部分文件不存在或已被删除", HttpStatus.NOT_FOUND);
        }
        files.forEach(access::requireDelete);
        access.requireNoExternalReference(files);
        removeAndCleanup(files, true);
    }

    /**
     * 内部清理已筛选逻辑文件，并在事务提交后删除无剩余引用的物理对象
     * @param files 待清理的逻辑文件列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseInternal(List<FileInfo> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        removeAndCleanup(files, false);
    }

    /**
     * 单遍流式上传并计算内容 SHA-256，按同存储配置复用已有物理对象并绑定提交/回滚清理钩子
     * @param request 已授权的文件属性与业务归属
     * @param input 调用方负责关闭的输入流
     * @param size 本次上传的字节数，允许零字节文件
     * @return 已登记的逻辑文件记录
     */
    @Override
    public FileInfo upload(FileUploadBO request, InputStream input, long size) {
        if (size < 0 || size > multipart.getMaxFileSize().toBytes()) {
            throw new FileException("文件大小超出限制", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String originalName = safeName(request.getFileName());
        String suffix = resolveSuffix(originalName);
        String contentType = safeContentType(request.getContentType(), originalName);

        StorageClient client = storageFactory.instance();
        String service = client.configKey();
        String objectKey = client.buildObjectKey(IdWorker.getId());

        MessageDigest digest = newSha256();
        boolean uploadedToStorage = false;
        try (UploadInputStream bounded = new UploadInputStream(input, size);
             DigestInputStream hashing = new DigestInputStream(bounded, digest)) {
            client.putObject(objectKey, hashing, size, contentType);
            uploadedToStorage = true;
            if (bounded.remaining != 0 || input.read() != -1) {
                throw new FileException("文件大小与上传声明不一致", HttpStatus.BAD_REQUEST);
            }
        } catch (FileException e) {
            if (uploadedToStorage) {
                deleteObjectQuietly(service, objectKey);
            }
            throw e;
        } catch (IOException e) {
            if (uploadedToStorage) {
                deleteObjectQuietly(service, objectKey);
            }
            throw new FileException("读取上传内容失败", e);
        } catch (RuntimeException e) {
            if (uploadedToStorage) {
                deleteObjectQuietly(service, objectKey);
            }
            throw e;
        }

        String sha256 = HexFormat.of().formatHex(digest.digest());
        return persistDedupFile(request, originalName, suffix, contentType, service, objectKey, sha256, size);
    }

    /**
     * 初始化秒传、直传、断点续传或新建分片上传会话
     * @param request 业务归属与上传者信息
     * @param init 文件名、大小与完整 SHA-256 摘要
     * @param maxFileSize 当前业务允许的最大文件字节数
     * @return 秒传结果或分片上传会话参数
     */
    @Override
    public FileUploadInitVO initUpload(FileUploadBO request, FileUploadInitDTO init, long maxFileSize) {
        long fileSize = init.getFileSize();
        if (fileSize < 0 || fileSize > maxFileSize) {
            throw new FileException("文件大小超出限制", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String originalName = safeName(init.getFileName());
        String suffix = resolveSuffix(originalName);
        String contentType = safeContentType(init.getContentType(), originalName);
        String sha256 = init.getSha256();

        StorageClient client = storageFactory.instance();
        String service = client.configKey();

        FileInfo instant = tryInstantDedup(request, originalName, suffix, contentType, service, sha256, fileSize);
        if (instant != null) {
            return instantResult(instant);
        }

        // 零字节文件直接写入空对象完成登记，无需占用 S3 分片上传会话
        if (fileSize == 0) {
            if (!EMPTY_SHA256.equals(sha256)) {
                throw new FileException("空文件摘要校验失败", HttpStatus.BAD_REQUEST);
            }
            FileInfo empty = upload(request, new ByteArrayInputStream(new byte[0]), 0L);
            return instantResult(empty);
        }

        // 不超过单分片阈值的小文件直接走单请求上传，避免无谓的 S3 分片会话开销
        if (fileSize <= CHUNK_SIZE_BYTES) {
            return FileUploadInitVO.builder()
                    .status("DIRECT")
                    .chunkSize(CHUNK_SIZE_BYTES)
                    .build();
        }

        LocalDateTime now = LocalDateTime.now();
        FileUploadSession resumable = uploadSessions.lambdaQuery()
                .eq(FileUploadSession::getUploaderId, request.getUploaderId())
                .eq(FileUploadSession::getService, service)
                .eq(FileUploadSession::getSha256, sha256)
                .eq(FileUploadSession::getFileSize, fileSize)
                .eq(FileUploadSession::getBizType, request.getBizType())
                .eq(request.getBizId() != null, FileUploadSession::getBizId, request.getBizId())
                .isNull(request.getBizId() == null, FileUploadSession::getBizId)
                .eq(FileUploadSession::getStatus, FileUploadSession.STATUS_UPLOADING)
                .gt(FileUploadSession::getExpireTime, now)
                .orderByDesc(FileUploadSession::getId)
                .last("LIMIT 1")
                .one();
        if (resumable != null) {
            List<UploadedPart> parts = client.listParts(resumable.getObjectKey(), resumable.getS3UploadId());
            if (parts != null) {
                uploadSessions.lambdaUpdate()
                        .eq(FileUploadSession::getId, resumable.getId())
                        .set(FileUploadSession::getOriginalName, originalName)
                        .set(FileUploadSession::getFileType, contentType)
                        .set(FileUploadSession::getExpireTime, now.plusHours(SESSION_TTL_HOURS))
                        .update();
                List<Integer> uploadedPartNumbers = parts.stream()
                        .filter(part -> part.getPartNumber() >= 1
                                && part.getPartNumber() <= resumable.getTotalParts()
                                && part.getSize() == expectedPartSize(resumable, part.getPartNumber()))
                        .map(UploadedPart::getPartNumber)
                        .toList();
                return sessionResult("RESUME", resumable, uploadedPartNumbers);
            }
            // 对象存储侧已清理该分片会话时同步标记中止，顺延创建新会话
            markSessionAborted(resumable.getId());
        }

        int totalParts = (int) ((fileSize + CHUNK_SIZE_BYTES - 1L) / CHUNK_SIZE_BYTES);
        if (totalParts < 1 || totalParts > MAX_PARTS) {
            throw new FileException("文件分片数量超出对象存储上限", HttpStatus.BAD_REQUEST);
        }

        String objectKey = client.buildObjectKey(IdWorker.getId());
        String s3UploadId = client.createMultipartUpload(objectKey, contentType);

        FileUploadSession session = FileUploadSession.builder()
                .id(IdWorker.getId())
                .uploaderId(request.getUploaderId())
                .service(service)
                .objectKey(objectKey)
                .s3UploadId(s3UploadId)
                .originalName(originalName)
                .fileType(contentType)
                .fileSize(fileSize)
                .sha256(sha256)
                .chunkSize(CHUNK_SIZE_BYTES)
                .totalParts(totalParts)
                .bizType(request.getBizType())
                .bizId(request.getBizId())
                .status(FileUploadSession.STATUS_UPLOADING)
                .expireTime(now.plusHours(SESSION_TTL_HOURS))
                .build();
        try {
            if (!uploadSessions.save(session)) {
                throw new FileException("创建分片上传会话失败");
            }
        } catch (RuntimeException e) {
            abortMultipartQuietly(service, objectKey, s3UploadId);
            throw e;
        }
        return sessionResult("UPLOADING", session, List.of());
    }

    /**
     * 校验会话归属与分片精确长度后流式直传单个分片至对象存储
     * @param sessionId 分片上传会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param operatorId 当前操作用户主键
     * @param input 调用方负责关闭的分片流
     * @param partSize 分片精确字节数
     * @return 已上传的分片回执
     */
    @Override
    public FileUploadPartVO uploadPart(Long sessionId, int partNumber, Long operatorId, InputStream input, long partSize) {
        FileUploadSession session = requireActiveSession(sessionId, operatorId);
        if (partNumber < 1 || partNumber > session.getTotalParts()) {
            throw new FileException("分片序号超出有效范围", HttpStatus.BAD_REQUEST);
        }
        long expectedSize = expectedPartSize(session, partNumber);
        if (partSize != expectedSize) {
            throw new FileException("分片大小与会话约定不一致", HttpStatus.BAD_REQUEST);
        }

        StorageClient client = storageFactory.instance(session.getService());
        String etag;
        try (UploadInputStream bounded = new UploadInputStream(input, partSize)) {
            etag = client.uploadPart(session.getObjectKey(), session.getS3UploadId(), partNumber, bounded, partSize);
            if (bounded.remaining != 0 || input.read() != -1) {
                throw new FileException("分片内容长度与声明不一致", HttpStatus.BAD_REQUEST);
            }
        } catch (IOException e) {
            throw new FileException("读取分片内容失败", e);
        }
        return new FileUploadPartVO(partNumber, etag);
    }

    /**
     * 向对象存储拉取权威分片清单并合并，合并后复核真实 SHA-256 摘要防止伪造指纹投毒去重池
     * @param sessionId 分片上传会话主键
     * @param operatorId 当前操作用户主键
     * @return 合并完成并登记的逻辑文件
     */
    @Override
    public FileInfo completeUpload(Long sessionId, Long operatorId) {
        FileUploadSession session = requireOwnedSession(sessionId, operatorId);
        if (Objects.equals(session.getStatus(), FileUploadSession.STATUS_COMPLETED) && session.getFileId() != null) {
            return getById(session.getFileId());
        }
        if (!Objects.equals(session.getStatus(), FileUploadSession.STATUS_UPLOADING)
                || !session.getExpireTime().isAfter(LocalDateTime.now())) {
            throw new FileException("上传会话已失效，请重新发起上传", HttpStatus.BAD_REQUEST);
        }

        StorageClient client = storageFactory.instance(session.getService());
        List<UploadedPart> uploaded = client.listParts(session.getObjectKey(), session.getS3UploadId());
        if (uploaded == null) {
            FileUploadSession latest = uploadSessions.getById(session.getId());
            if (latest != null && Objects.equals(latest.getStatus(), FileUploadSession.STATUS_COMPLETED)
                    && latest.getFileId() != null) {
                return getById(latest.getFileId());
            }
            throw new FileException("上传会话在对象存储侧已失效，请重新发起上传", HttpStatus.BAD_REQUEST);
        }
        if (uploaded.size() != session.getTotalParts()) {
            throw new FileException("存在未上传完成的分片，无法合并", HttpStatus.BAD_REQUEST);
        }
        long totalSize = 0L;
        for (int index = 0; index < uploaded.size(); index++) {
            UploadedPart part = uploaded.get(index);
            int expectedPartNumber = index + 1;
            if (part.getPartNumber() != expectedPartNumber
                    || part.getSize() != expectedPartSize(session, expectedPartNumber)) {
                throw new FileException("分片序号或大小不连续，请重新上传缺失分片", HttpStatus.BAD_REQUEST);
            }
            totalSize += part.getSize();
        }
        if (totalSize != session.getFileSize()) {
            throw new FileException("合并后文件大小与声明不一致", HttpStatus.BAD_REQUEST);
        }

        client.completeMultipartUpload(session.getObjectKey(), session.getS3UploadId(), uploaded);

        // 合并完成后流式回读复核真实长度与 SHA-256，防止恶意请求伪造摘要污染去重池
        if (!verifyStoredObject(client, session.getObjectKey(), session.getFileSize(), session.getSha256())) {
            deleteObjectQuietly(session.getService(), session.getObjectKey());
            markSessionAborted(session.getId());
            throw new FileException("文件内容与校验摘要不一致，已拒绝入库", HttpStatus.BAD_REQUEST);
        }

        FileUploadBO request = FileUploadBO.builder()
                .fileName(session.getOriginalName())
                .contentType(session.getFileType())
                .bizType(session.getBizType())
                .bizId(session.getBizId())
                .uploaderId(session.getUploaderId())
                .build();
        String suffix = resolveSuffix(session.getOriginalName());
        boolean[] cleanupRegistered = {false};
        boolean[] alreadyCompleted = {false};
        try {
            return transaction.execute(status -> {
                FileUploadSession locked = uploadSessions.lambdaQuery()
                        .eq(FileUploadSession::getId, session.getId())
                        .last("FOR UPDATE")
                        .one();
                if (locked == null) {
                    throw new FileException("上传会话不存在", HttpStatus.NOT_FOUND);
                }
                if (Objects.equals(locked.getStatus(), FileUploadSession.STATUS_COMPLETED) && locked.getFileId() != null) {
                    alreadyCompleted[0] = true;
                    return getById(locked.getFileId());
                }
                if (!Objects.equals(locked.getStatus(), FileUploadSession.STATUS_UPLOADING)) {
                    throw new FileException("上传会话已中止", HttpStatus.BAD_REQUEST);
                }

                FileInfo created = registerFileInTransaction(
                        request, locked.getOriginalName(), suffix, locked.getFileType(),
                        locked.getService(), locked.getObjectKey(), locked.getSha256(), locked.getFileSize(),
                        cleanupRegistered);

                uploadSessions.lambdaUpdate()
                        .eq(FileUploadSession::getId, locked.getId())
                        .set(FileUploadSession::getStatus, FileUploadSession.STATUS_COMPLETED)
                        .set(FileUploadSession::getFileId, created.getId())
                        .update();
                return created;
            });
        } catch (RuntimeException e) {
            if (!cleanupRegistered[0] && !alreadyCompleted[0]) {
                deleteObjectQuietly(session.getService(), session.getObjectKey());
            }
            throw e;
        }
    }

    /**
     * 主动中止未完成的分片上传并清理对象存储临时分片
     * @param sessionId 分片上传会话主键
     * @param operatorId 当前操作用户主键
     */
    @Override
    public void abortUpload(Long sessionId, Long operatorId) {
        FileUploadSession session = requireOwnedSession(sessionId, operatorId);
        if (!Objects.equals(session.getStatus(), FileUploadSession.STATUS_UPLOADING)) {
            return;
        }
        markSessionAborted(session.getId());
        abortMultipartQuietly(session.getService(), session.getObjectKey(), session.getS3UploadId());
    }

    /**
     * 尝试按内容指纹命中同存储配置的已有文件并立即登记逻辑文件，通过主键行锁防止与并发删除竞态
     * @param request 业务归属与上传者信息
     * @param originalName 已校验原始文件名
     * @param suffix 文件扩展名
     * @param contentType 规范化媒体类型
     * @param service 目标存储配置标识
     * @param sha256 小写十六进制 SHA-256
     * @param fileSize 精确字节数
     * @return 命中秒传时返回新建逻辑文件，否则返回 null
     */
    private FileInfo tryInstantDedup(FileUploadBO request, String originalName, String suffix, String contentType,
                                     String service, String sha256, long fileSize) {
        return transaction.execute(status -> {
            FileInfo existing = findReusableFile(service, sha256, fileSize);
            if (existing == null) {
                return null;
            }
            return saveLogicalFile(request, originalName, suffix, contentType,
                    existing.getService(), existing.getFileName(), existing.getSha256(), existing.getFileSize());
        });
    }

    /**
     * 将已上传物理对象在短事务内去重登记并绑定提交/回滚清理补偿
     * @param request 业务归属与上传者信息
     * @param originalName 原始文件名
     * @param suffix 文件扩展名
     * @param contentType 媒体类型
     * @param service 存储配置标识
     * @param objectKey 新上传物理对象键
     * @param sha256 内容 SHA-256
     * @param size 精确字节数
     * @return 已登记的逻辑文件
     */
    private FileInfo persistDedupFile(FileUploadBO request, String originalName, String suffix, String contentType,
                                      String service, String objectKey, String sha256, long size) {
        boolean[] cleanupRegistered = {false};
        try {
            return transaction.execute(status -> registerFileInTransaction(
                    request, originalName, suffix, contentType, service, objectKey, sha256, size, cleanupRegistered));
        } catch (RuntimeException e) {
            if (!cleanupRegistered[0]) {
                deleteObjectQuietly(service, objectKey);
            }
            throw e;
        }
    }

    /**
     * 在当前事务内复用已有物理对象或绑定本次新对象，并注册多余对象与回滚补偿清理
     * @param request 业务归属与上传者信息
     * @param originalName 原始文件名
     * @param suffix 文件扩展名
     * @param contentType 媒体类型
     * @param service 存储配置标识
     * @param objectKey 本次新上传物理对象键
     * @param sha256 内容 SHA-256
     * @param size 精确字节数
     * @param cleanupRegistered 标记事务清理钩子是否已注册
     * @return 已保存的逻辑文件记录
     */
    private FileInfo registerFileInTransaction(FileUploadBO request, String originalName, String suffix,
                                               String contentType, String service, String objectKey,
                                               String sha256, long size, boolean[] cleanupRegistered) {
        FileInfo existing = findReusableFile(service, sha256, size);
        if (existing != null) {
            FileInfo file = saveLogicalFile(request, originalName, suffix, contentType,
                    existing.getService(), existing.getFileName(), existing.getSha256(), existing.getFileSize());
            registerCleanup(service, objectKey, true, cleanupRegistered);
            return file;
        }
        FileInfo file = saveLogicalFile(request, originalName, suffix, contentType, service, objectKey, sha256, size);
        registerCleanup(service, objectKey, false, cleanupRegistered);
        return file;
    }

    /**
     * 先按去重索引无锁探测候选主键，再仅对主键行加排他锁，避免二级索引间隙锁死锁同时阻断并发删除竞态
     * @param service 存储配置标识
     * @param sha256 内容小写十六进制 SHA-256
     * @param fileSize 精确字节数
     * @return 仍存活且已加锁的可复用文件记录，不存在时为空
     */
    private FileInfo findReusableFile(String service, String sha256, long fileSize) {
        FileInfo candidate = fileEntityService.lambdaQuery()
                .select(FileInfo::getId)
                .eq(FileInfo::getService, service)
                .eq(FileInfo::getSha256, sha256)
                .eq(FileInfo::getFileSize, fileSize)
                .orderByAsc(FileInfo::getId)
                .last("LIMIT 1")
                .one();
        if (candidate == null) {
            return null;
        }
        return fileEntityService.lambdaQuery()
                .eq(FileInfo::getId, candidate.getId())
                .last("FOR UPDATE")
                .one();
    }

    /**
     * 写入指向指定物理对象键的逻辑文件记录
     * @param request 业务归属与上传者信息
     * @param originalName 原始文件名
     * @param suffix 文件扩展名
     * @param contentType 媒体类型
     * @param service 存储配置标识
     * @param objectKey 桶内物理对象键
     * @param sha256 内容 SHA-256
     * @param fileSize 文件大小（字节）
     * @return 已落库的逻辑文件记录
     */
    private FileInfo saveLogicalFile(FileUploadBO request, String originalName, String suffix, String contentType,
                                     String service, String objectKey, String sha256, long fileSize) {
        FileInfo file = FileInfo.builder()
                .id(IdWorker.getId())
                .fileName(objectKey)
                .service(service)
                .sha256(sha256)
                .originalName(originalName)
                .fileSuffix(suffix)
                .fileType(contentType)
                .fileSize(fileSize)
                .bizType(request.getBizType())
                .bizId(request.getBizId())
                .createdBy(request.getUploaderId())
                .updatedBy(request.getUploaderId())
                .build();
        if (!fileEntityService.save(file)) {
            throw new FileException("保存文件记录失败");
        }
        return file;
    }

    /**
     * 按确定顺序锁定关联物理对象键的全部引用行，删除目标记录后仅在事务提交时清理无剩余引用的物理对象
     * @param files 待删除的逻辑文件列表
     * @param strict true 表示要求全部目标记录均仍存在；false 允许忽略已被并发删除的草稿
     */
    private void removeAndCleanup(List<FileInfo> files, boolean strict) {
        Set<Long> targetIds = files.stream()
                .map(FileInfo::getId)
                .collect(Collectors.toSet());
        List<ObjectKey> keys = files.stream()
                .map(file -> new ObjectKey(file.getService(), file.getFileName()))
                .distinct()
                .sorted(Comparator.comparing(ObjectKey::getService).thenComparing(ObjectKey::getFileName))
                .toList();

        Set<Long> lockedTargetIds = new HashSet<>();
        List<ObjectKey> unreferenced = new ArrayList<>();
        for (ObjectKey key : keys) {
            List<FileInfo> refs = fileEntityService.lambdaQuery()
                    .select(FileInfo::getId)
                    .eq(FileInfo::getService, key.getService())
                    .eq(FileInfo::getFileName, key.getFileName())
                    .orderByAsc(FileInfo::getId)
                    .last("FOR UPDATE")
                    .list();
            boolean matchedTarget = false;
            boolean hasOtherRef = false;
            for (FileInfo ref : refs) {
                if (targetIds.contains(ref.getId())) {
                    lockedTargetIds.add(ref.getId());
                    matchedTarget = true;
                } else {
                    hasOtherRef = true;
                }
            }
            if (matchedTarget && !hasOtherRef) {
                unreferenced.add(key);
            }
        }
        if (strict && lockedTargetIds.size() != targetIds.size()) {
            throw new FileException("部分文件不存在或已被删除", HttpStatus.NOT_FOUND);
        }
        if (lockedTargetIds.isEmpty()) {
            return;
        }
        if (!fileEntityService.removeByIds(lockedTargetIds)) {
            throw new FileException("删除文件记录失败");
        }
        if (!unreferenced.isEmpty()) {
            deleteAfterCommit(unreferenced);
        }
    }

    /**
     * 在当前事务提交后清理已无任何逻辑文件引用的物理对象
     * @param unreferenced 待清理的物理对象键列表
     */
    private void deleteAfterCommit(List<ObjectKey> unreferenced) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            unreferenced.forEach(key -> deleteObjectQuietly(key.getService(), key.getFileName()));
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                unreferenced.forEach(key -> deleteObjectQuietly(key.getService(), key.getFileName()));
            }
        });
    }

    /**
     * 注册事务结束时的物理对象清理动作
     * @param service 存储配置标识
     * @param objectKey 本次上传的物理对象键
     * @param deleteAlways true 表示重复对象无论提交或回滚均需清理；false 表示仅事务回滚时补偿清理
     * @param cleanupRegistered 标记清理钩子是否已接管
     */
    private void registerCleanup(String service, String objectKey, boolean deleteAlways, boolean[] cleanupRegistered) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            if (deleteAlways) {
                cleanupRegistered[0] = true;
                deleteObjectQuietly(service, objectKey);
            }
            return;
        }
        cleanupRegistered[0] = true;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (deleteAlways || status != STATUS_COMMITTED) {
                    deleteObjectQuietly(service, objectKey);
                }
            }
        });
    }

    /**
     * 回读刚合并的对象核验精确长度与 SHA-256 摘要
     * @param client 目标存储客户端
     * @param objectKey 合并后的对象键
     * @param expectedSize 期望字节数
     * @param expectedSha256 期望小写 SHA-256
     * @return 一致返回 true
     */
    private boolean verifyStoredObject(StorageClient client, String objectKey, long expectedSize, String expectedSha256) {
        MessageDigest digest = newSha256();
        try (InputStream raw = client.openObject(objectKey);
             DigestInputStream hashing = new DigestInputStream(raw, digest)) {
            long actualSize = hashing.transferTo(OutputStream.nullOutputStream());
            if (actualSize != expectedSize) {
                return false;
            }
            String actualSha256 = HexFormat.of().formatHex(digest.digest());
            return expectedSha256.equals(actualSha256);
        } catch (IOException e) {
            log.warn("复核分片合并对象摘要失败 key={}", objectKey, e);
            return false;
        }
    }

    /**
     * 仅对上传中会话标记已中止，避免覆盖并发已完成状态
     * @param sessionId 会话主键
     */
    private void markSessionAborted(Long sessionId) {
        uploadSessions.lambdaUpdate()
                .eq(FileUploadSession::getId, sessionId)
                .eq(FileUploadSession::getStatus, FileUploadSession.STATUS_UPLOADING)
                .set(FileUploadSession::getStatus, FileUploadSession.STATUS_ABORTED)
                .update();
    }

    /**
     * 加载会话并校验属于当前操作者
     * @param sessionId 会话主键
     * @param operatorId 当前用户主键
     * @return 已授权会话
     */
    private FileUploadSession requireOwnedSession(Long sessionId, Long operatorId) {
        FileUploadSession session = uploadSessions.getById(sessionId);
        if (session == null || !Objects.equals(session.getUploaderId(), operatorId)) {
            throw new FileException("上传会话不存在或无权操作", HttpStatus.NOT_FOUND);
        }
        return session;
    }

    /**
     * 加载会话并校验处于未过期上传中状态
     * @param sessionId 会话主键
     * @param operatorId 当前用户主键
     * @return 活跃上传会话
     */
    private FileUploadSession requireActiveSession(Long sessionId, Long operatorId) {
        FileUploadSession session = requireOwnedSession(sessionId, operatorId);
        if (!Objects.equals(session.getStatus(), FileUploadSession.STATUS_UPLOADING)
                || !session.getExpireTime().isAfter(LocalDateTime.now())) {
            throw new FileException("上传会话已失效，请重新发起上传", HttpStatus.BAD_REQUEST);
        }
        return session;
    }

    /**
     * 计算指定分片序号的精确期望字节数
     * @param session 上传会话
     * @param partNumber 分片序号（1 开始）
     * @return 精确期望字节数
     */
    private long expectedPartSize(FileUploadSession session, int partNumber) {
        if (partNumber < session.getTotalParts()) {
            return session.getChunkSize();
        }
        return session.getFileSize() - (long) (session.getTotalParts() - 1) * session.getChunkSize();
    }

    /**
     * 构造秒传命中响应
     * @param file 已登记逻辑文件
     * @return 秒传响应视图
     */
    private FileUploadInitVO instantResult(FileInfo file) {
        return FileUploadInitVO.builder()
                .status("INSTANT")
                .file(BeanUtil.copyProperties(file, AdminFileVO.class))
                .build();
    }

    /**
     * 构造新建或断点续传会话响应
     * @param status RESUME 或 UPLOADING
     * @param session 上传会话
     * @param uploadedParts 已上传分片序号列表
     * @return 初始化响应视图
     */
    private FileUploadInitVO sessionResult(String status, FileUploadSession session, List<Integer> uploadedParts) {
        return FileUploadInitVO.builder()
                .status(status)
                .sessionId(session.getId().toString())
                .chunkSize(session.getChunkSize())
                .totalParts(session.getTotalParts())
                .uploadedParts(uploadedParts)
                .build();
    }

    /**
     * 静默清理多余或无引用物理对象，失败仅记告警日志不覆盖主异常
     * @param service 存储配置标识
     * @param objectKey 桶内对象键
     */
    private void deleteObjectQuietly(String service, String objectKey) {
        try {
            storageFactory.instance(service).deleteObject(objectKey);
        } catch (RuntimeException e) {
            log.warn("清理物理对象失败 service={} key={}", service, objectKey, e);
        }
    }

    /**
     * 静默中止底层对象存储分片会话
     * @param service 存储配置标识
     * @param objectKey 桶内对象键
     * @param s3UploadId S3 分片标识
     */
    private void abortMultipartQuietly(String service, String objectKey, String s3UploadId) {
        try {
            storageFactory.instance(service).abortMultipartUpload(objectKey, s3UploadId);
        } catch (RuntimeException e) {
            log.warn("中止分片会话失败 service={} key={}", service, objectKey, e);
        }
    }

    /**
     * 校验原始文件名，拒绝路径分隔符与控制字符
     * @param name 原始文件名
     * @return 通过校验的原始文件名
     */
    private String safeName(String name) {
        if (name == null
                || name.isBlank()
                || name.length() > 255
                || name.contains("/")
                || name.contains("\\")
                || name.chars().anyMatch(character -> character < 32 || character == 127)) {
            throw new FileException("非法文件名", HttpStatus.BAD_REQUEST);
        }
        return name;
    }

    /**
     * 提取并校验含前导点的文件后缀
     * @param originalName 已校验原始文件名
     * @return 含前导点的扩展名，无扩展名时为空串
     */
    private String resolveSuffix(String originalName) {
        String ext = FileUtil.extName(originalName);
        String suffix = ext.isEmpty() ? "" : "." + ext;
        if (suffix.length() > 16) {
            throw new FileException("文件后缀过长", HttpStatus.BAD_REQUEST);
        }
        return suffix;
    }

    /**
     * 优先保留合法声明媒体类型，缺失或泛化二进制类型时按文件名后缀推断安全类型
     * @param declared 声明的媒体类型，可为空
     * @param fileName 原始文件名
     * @return 合法媒体类型文本
     */
    private String safeContentType(String declared, String fileName) {
        if (StringUtils.hasText(declared) && !MediaType.APPLICATION_OCTET_STREAM_VALUE.equalsIgnoreCase(declared.trim())) {
            try {
                return MediaType.parseMediaType(declared.trim()).toString();
            } catch (Exception ignored) {
                // 声明类型非法时降级按文件名后缀识别
            }
        }
        if (StringUtils.hasText(fileName)) {
            String detected = FileUtil.getMimeType(fileName);
            if (StringUtils.hasText(detected)) {
                try {
                    return MediaType.parseMediaType(detected).toString();
                } catch (Exception ignored) {
                    // 无法解析时回退二进制流类型
                }
            }
        }
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    /**
     * 创建新的 SHA-256 摘要器实例
     * @return SHA-256 摘要计算器
     */
    private static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * 同存储配置内的物理对象定位键
     */
    private static final class ObjectKey {

        private final String service;
        private final String fileName;

        private ObjectKey(String service, String fileName) {
            this.service = service;
            this.fileName = fileName;
        }

        private String getService() {
            return service;
        }

        private String getFileName() {
            return fileName;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ObjectKey key)) {
                return false;
            }
            return Objects.equals(service, key.service) && Objects.equals(fileName, key.fileName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(service, fileName);
        }
    }

    /**
     * 将本次上传限制在声明长度内，调用方仍负责关闭原始流
     */
    private static final class UploadInputStream extends InputStream {

        private final InputStream source;
        private long remaining;

        private UploadInputStream(InputStream source, long size) {
            this.source = source;
            this.remaining = size;
        }

        @Override
        public int read() throws IOException {
            if (remaining == 0) {
                return -1;
            }
            int value = source.read();
            if (value != -1) {
                remaining--;
            }
            return value;
        }

        @Override
        public int read(byte[] bytes, int offset, int length) throws IOException {
            if (length == 0) {
                return 0;
            }
            if (remaining == 0) {
                return -1;
            }
            int count = source.read(bytes, offset, (int) Math.min(length, remaining));
            if (count > 0) {
                remaining -= count;
            }
            return count;
        }
    }
}
