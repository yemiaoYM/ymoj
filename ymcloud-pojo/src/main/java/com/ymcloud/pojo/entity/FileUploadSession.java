package com.ymcloud.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ymcloud.pojo.enums.FileBizType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 分片上传与断点续传会话记录
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("file_upload_session")
public class FileUploadSession {

    /**
     * 会话状态：上传中
     */
    public static final int STATUS_UPLOADING = 0;

    /**
     * 会话状态：已完成合并
     */
    public static final int STATUS_COMPLETED = 1;

    /**
     * 会话状态：已中止或过期清理
     */
    public static final int STATUS_ABORTED = 2;

    /**
     * 会话雪花主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 上传者用户 ID
     */
    private Long uploaderId;

    /**
     * 创建会话时锁定的存储配置标识
     */
    private String service;

    /**
     * 本次会话独占的桶内对象键
     */
    private String objectKey;

    /**
     * 对象存储返回的分片上传标识
     */
    private String s3UploadId;

    /**
     * 原始文件名
     */
    private String originalName;

    /**
     * 媒体类型
     */
    private String fileType;

    /**
     * 声明的完整文件字节数
     */
    private Long fileSize;

    /**
     * 整文件小写十六进制 SHA-256 摘要
     */
    private String sha256;

    /**
     * 服务端下发的固定分片大小（字节）
     */
    private Integer chunkSize;

    /**
     * 总分片数量
     */
    private Integer totalParts;

    /**
     * 归属业务类型
     */
    private FileBizType bizType;

    /**
     * 归属业务记录编号
     */
    private Long bizId;

    /**
     * 会话生命周期状态
     */
    private Integer status;

    /**
     * 合并完成后生成的逻辑文件主键
     */
    private Long fileId;

    /**
     * 会话过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}
