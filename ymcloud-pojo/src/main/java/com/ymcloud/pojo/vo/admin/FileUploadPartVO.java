package com.ymcloud.pojo.vo.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 单个分片上传成功后的回执信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadPartVO {

    /**
     * 已上传的分片序号
     */
    private Integer partNumber;

    /**
     * 对象存储返回的分片 ETag
     */
    private String etag;
}
