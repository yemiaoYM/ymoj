package com.ymcloud.web.controller.common;

import com.ymcloud.pojo.bo.OpenedFile;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.web.service.file.FileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 公开及受权文件在线展示与附件下载接口
 */
@RestController
@RequestMapping("/files")
public class FileController {

    @Autowired
    private FileService fileService;

    /**
     * 在线返回当前访问上下文允许读取的文件
     * @param fileId 文件主键
     * @param contestId 可选比赛 ID
     * @return 文件内容和响应头
     */
    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> open(@PathVariable("fileId") Long fileId,
                                         @RequestParam(value = "contestId", required = false) Long contestId) {
        OpenedFile opened = fileService.open(fileId, contestId);
        try {
            FileInfo file = opened.getFile();
            CacheControl cacheControl = file.getBizType() == FileBizType.GENERAL
                    ? CacheControl.maxAge(Duration.ofDays(7)).cachePublic()
                    : CacheControl.noStore();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(opened.getContentType()))
                    .contentLength(file.getFileSize())
                    .cacheControl(cacheControl)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(new InputStreamResource(opened.getStream()));
        } catch (RuntimeException e) {
            closeQuietly(opened);
            throw e;
        }
    }

    /**
     * 以附件形式下载当前访问上下文允许读取的文件
     * @param fileId 文件主键
     * @param contestId 可选比赛 ID
     * @return 文件内容和附件下载响应头
     */
    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> download(@PathVariable("fileId") Long fileId,
                                             @RequestParam(value = "contestId", required = false) Long contestId) {
        OpenedFile opened = fileService.open(fileId, contestId);
        try {
            FileInfo file = opened.getFile();
            ContentDisposition disposition = ContentDisposition.attachment()
                    .filename(file.getOriginalName(), StandardCharsets.UTF_8)
                    .build();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(opened.getContentType()))
                    .contentLength(file.getFileSize())
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                    .header("X-Content-Type-Options", "nosniff")
                    .body(new InputStreamResource(opened.getStream()));
        } catch (RuntimeException e) {
            closeQuietly(opened);
            throw e;
        }
    }

    /**
     * 响应组装异常时释放底层对象流
     * @param opened 已打开的文件句柄
     */
    private static void closeQuietly(OpenedFile opened) {
        try {
            opened.close();
        } catch (IOException ignored) {
            // 保留原始响应组装异常
        }
    }
}
