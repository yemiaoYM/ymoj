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
 * @CreateTime: 2025-08-02
 * @Description: 逻辑文件元数据，主键同时用于业务关联与文件访问
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("file")
public class FileInfo {

    /**
     * 文件主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 原始文件名，例如 data.zip
     */
    private String originalName;

    /**
     * 文件媒体类型，例如 application/zip、image/png
     */
    private String fileType;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 含前导点的文件扩展名，例如 .zip、.png
     */
    private String fileSuffix;

    /**
     * 存储配置标识，切换默认配置不改变已有文件的位置
     */
    private String service;

    /**
     * 桶内不可变物理对象键
     */
    private String fileName;

    /**
     * 内容小写十六进制 SHA-256 摘要，历史未计算摘要的文件为空
     */
    private String sha256;

    /**
     * 创建者用户 ID
     */
    private Long createdBy;

    /**
     * 最后修改文件元数据的用户 ID
     */
    private Long updatedBy;

    /**
     * 业务类型：0=通用，1=题目业务，2=比赛业务，3=公告业务，5=测试数据
     */
    private FileBizType bizType;

    /**
     * 业务记录编号，未绑定资源时为空
     */
    private Long bizId;

    /**
     * 上传时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}
