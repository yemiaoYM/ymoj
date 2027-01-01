package com.ymcloud.web.service.file.impl;

import cn.hutool.core.io.FileTypeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.exception.file.FileException;
import com.ymcloud.core.security.utils.SecurityUtils;
import com.ymcloud.pojo.bo.FileUploadBO;
import com.ymcloud.pojo.bo.ImageUploadBO;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.web.service.admin.FileAccessPolicy;
import com.ymcloud.web.service.file.FileService;
import com.ymcloud.web.service.file.ImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-28
 * @Description: 统一图片格式校验、单次内存读入与原图去重存储
 */
@Service
public class ImageServiceImpl implements ImageService {

    private static final Map<String, String> MIME_BY_TYPE = Map.of(
            "jpg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp",
            "gif", "image/gif"
    );

    @Autowired
    private FileService storedFiles;

    @Autowired
    private FileAccessPolicy access;

    /**
     * 校验真实格式并保存公开图片原始内容
     * @param upload 不超过 3 MiB 的 JPEG、PNG、WebP 或 GIF 图片
     * @return 已登记的文件主键
     */
    @Override
    public Long upload(MultipartFile upload) {
        ImageUploadBO bo = ImageUploadBO.builder()
                .uploaderId(SecurityUtils.getUserId())
                .maxBytes(3 * 1024 * 1024)
                .bizType(FileBizType.GENERAL)
                .build();
        return saveImage(upload, bo);
    }

    /**
     * 上传已授权的图片（支持公开图片及正文草稿插图）
     * @param upload 已选择的图片
     * @param bo 业务归属与大小约束
     * @return 已登记的文件主键
     */
    @Override
    public Long upload(MultipartFile upload, ImageUploadBO bo) {
        access.requireImageUpload(bo.getBizType(), bo.getBizId());
        return saveImage(upload, bo);
    }

    /**
     * 单次读取有界图片字节并完成扩展名、魔数校验与去重存储
     * @param upload 接收的图片
     * @param bo 业务参数
     * @return 已登记的文件主键
     */
    private Long saveImage(MultipartFile upload, ImageUploadBO bo) {
        long size = upload.getSize();
        if (size <= 0) {
            throw new FileException("图片不能为空", HttpStatus.BAD_REQUEST);
        }
        if (size > bo.getMaxBytes()) {
            throw new FileException("图片不能超过" + bo.getMaxBytes() / (1024 * 1024) + "MB", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String originalName = upload.getOriginalFilename();
        String ext = FileUtil.extName(originalName);
        String normalizedExt = "jpeg".equalsIgnoreCase(ext) ? "jpg" : StrUtil.emptyToDefault(ext, "").toLowerCase(Locale.ROOT);
        if (!MIME_BY_TYPE.containsKey(normalizedExt)) {
            throw new FileException("不支持的图片格式", HttpStatus.UNSUPPORTED_TYPE);
        }

        byte[] content;
        try {
            content = upload.getBytes();
        } catch (IOException e) {
            throw new FileException("图片读取失败", HttpStatus.ERROR, e);
        }
        if (content.length == 0 || content.length > bo.getMaxBytes()) {
            throw new FileException("图片大小超出限制", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String detectedType = FileTypeUtil.getType(new ByteArrayInputStream(content));
        if (detectedType == null || !normalizedExt.equalsIgnoreCase(detectedType)) {
            throw new FileException("文件内容不是受支持的图片", HttpStatus.UNSUPPORTED_TYPE);
        }
        String contentType = MIME_BY_TYPE.get(normalizedExt);

        FileUploadBO request = new FileUploadBO(originalName, contentType, bo.getBizType(), bo.getBizId(), bo.getUploaderId());
        return storedFiles.upload(request, new ByteArrayInputStream(content), content.length).getId();
    }
}
