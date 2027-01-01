package com.ymcloud.core.storage.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 对象存储返回的已上传分片元数据
 */
@Getter
@AllArgsConstructor
public class UploadedPart {

    /**
     * 分片序号，从 1 开始
     */
    private final int partNumber;

    /**
     * 对象存储返回的分片 ETag
     */
    private final String etag;

    /**
     * 对象存储记录的分片字节大小
     */
    private final long size;
}
