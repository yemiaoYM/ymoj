package com.ymcloud.pojo.vo.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 文件秒传或分片上传初始化结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadInitVO {

    /**
     * 初始化结果状态：INSTANT 表示秒传完成，DIRECT 表示小文件直传，RESUME 表示断点续传，UPLOADING 表示新建分片会话
     */
    private String status;

    /**
     * 十进制分片上传会话主键，秒传命中时为空
     */
    private String sessionId;

    /**
     * 服务端下发的固定分片大小（字节），秒传命中时为空
     */
    private Integer chunkSize;

    /**
     * 总分片数，秒传命中时为空
     */
    private Integer totalParts;

    /**
     * 断点续传时已上传完成的分片序号列表
     */
    private List<Integer> uploadedParts;

    /**
     * 秒传命中后立即登记的逻辑文件信息
     */
    private AdminFileVO file;
}
