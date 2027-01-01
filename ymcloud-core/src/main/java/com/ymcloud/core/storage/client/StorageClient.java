package com.ymcloud.core.storage.client;

import com.ymcloud.core.storage.model.UploadedPart;

import java.io.InputStream;
import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-18
 * @Description: 对象存储最小协议接口，隔离底层 SDK 依赖与业务实现
 */
public interface StorageClient extends AutoCloseable {

    /**
     * 返回所属存储配置标识
     * @return 存储配置标识
     */
    String configKey();

    /**
     * 为新物理对象生成不可变且唯一的对象键
     * @param objectId 物理对象主键
     * @return 桶内对象键
     */
    String buildObjectKey(Long objectId);

    /**
     * 流式写入完整对象，允许零字节空对象
     * @param objectKey 桶内对象键
     * @param input 调用方负责关闭的内容流
     * @param contentLength 精确字节长度
     * @param contentType 媒体类型
     */
    void putObject(String objectKey, InputStream input, long contentLength, String contentType);

    /**
     * 流式打开已存储对象，调用方负责关闭返回流
     * @param objectKey 桶内对象键
     * @return 对象内容输入流
     */
    InputStream openObject(String objectKey);

    /**
     * 幂等删除物理对象，目标不存在时视作已删除
     * @param objectKey 桶内对象键
     */
    void deleteObject(String objectKey);

    /**
     * 初始化分片上传会话
     * @param objectKey 桶内对象键
     * @param contentType 媒体类型
     * @return 底层对象存储返回的分片上传标识
     */
    String createMultipartUpload(String objectKey, String contentType);

    /**
     * 上传单个分片并返回分片 ETag
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     * @param partNumber 分片序号，从 1 开始
     * @param input 调用方负责关闭的分片内容流
     * @param partSize 分片精确字节长度
     * @return 对象存储返回的分片 ETag
     */
    String uploadPart(String objectKey, String uploadId, int partNumber, InputStream input, long partSize);

    /**
     * 查询对象存储中该分片上传会话已上传完成的全部权威分片，会话已失效时返回 null
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     * @return 按分片序号升序排列的已上传分片列表，会话不存在时返回 null
     */
    List<UploadedPart> listParts(String objectKey, String uploadId);

    /**
     * 按分片序号合并全部分片生成最终对象
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     * @param parts 按序号升序排列的已上传分片
     */
    void completeMultipartUpload(String objectKey, String uploadId, List<UploadedPart> parts);

    /**
     * 幂等中止未完成的分片上传并释放临时分片
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     */
    void abortMultipartUpload(String objectKey, String uploadId);

    /**
     * 释放底层连接资源
     */
    @Override
    void close();
}
