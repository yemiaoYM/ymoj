package com.ymcloud.pojo.dto.admin;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 文件秒传探测及分片上传初始化请求
 */
@Data
public class FileUploadInitDTO {

    /**
     * 原始文件名
     */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 255, message = "文件名不能超过255个字符")
    private String fileName;

    /**
     * 声明的媒体类型，可为空
     */
    @Size(max = 128, message = "媒体类型长度不能超过128个字符")
    private String contentType;

    /**
     * 完整文件字节数，允许 0 字节文件
     */
    @NotNull(message = "文件大小不能为空")
    @Min(value = 0, message = "文件大小不能为负数")
    private Long fileSize;

    /**
     * 客户端计算的完整文件小写十六进制 SHA-256
     */
    @NotBlank(message = "文件摘要不能为空")
    @Pattern(regexp = "^[0-9a-f]{64}$", message = "文件 SHA-256 格式不正确")
    private String sha256;
}
