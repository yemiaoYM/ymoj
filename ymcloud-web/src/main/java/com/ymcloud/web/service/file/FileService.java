package com.ymcloud.web.service.file;

import com.ymcloud.pojo.bo.FileUploadBO;
import com.ymcloud.pojo.bo.OpenedFile;
import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;

import java.io.InputStream;
import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-16
 * @Description: 文件应用服务，统一负责上传去重、分片断点续传、受控读取与引用计数释放
 */
public interface FileService {

    /**
     * 流式上传单个文件并按内容指纹自动执行物理对象去重
     * @param request 业务调用方已授权的创建参数
     * @param input 调用方负责关闭的内容流
     * @param size 声明的上传字节数，允许零字节文件
     * @return 已登记的逻辑文件元数据
     */
    FileInfo upload(FileUploadBO request, InputStream input, long size);

    /**
     * 初始化秒传探测、断点续传或新建分片上传会话
     * @param request 业务归属与上传者信息
     * @param init 文件名、大小与完整 SHA-256 摘要
     * @param maxFileSize 当前业务允许的最大文件字节数
     * @return 秒传结果或分片上传会话参数
     */
    FileUploadInitVO initUpload(FileUploadBO request, FileUploadInitDTO init, long maxFileSize);

    /**
     * 上传分片会话中的单个分片并记录 ETag
     * @param sessionId 分片上传会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param operatorId 当前操作用户主键
     * @param input 调用方负责关闭的分片流
     * @param partSize 分片精确字节数
     * @return 已保存的分片回执
     */
    FileUploadPartVO uploadPart(Long sessionId, int partNumber, Long operatorId, InputStream input, long partSize);

    /**
     * 合并已上传全部分片，复核真实内容摘要后登记逻辑文件与物理对象
     * @param sessionId 分片上传会话主键
     * @param operatorId 当前操作用户主键
     * @return 合并并登记完成的逻辑文件
     */
    FileInfo completeUpload(Long sessionId, Long operatorId);

    /**
     * 主动中止未完成的分片上传会话并释放底层分片
     * @param sessionId 分片上传会话主键
     * @param operatorId 当前操作用户主键
     */
    void abortUpload(Long sessionId, Long operatorId);

    /**
     * 按主键查询已登记文件
     * @param fileId 文件主键
     * @return 已存在的文件元数据
     */
    FileInfo getById(Long fileId);

    /**
     * 校验普通或正文文件访问权限并打开底层对象流
     * @param fileId 文件主键
     * @param contestId 可选的比赛访问上下文
     * @return 调用方负责关闭的文件句柄
     */
    OpenedFile open(Long fileId, Long contestId);

    /**
     * 按已校验归属的文件记录直接打开底层对象流，供测试数据等专属入口复用
     * @param file 已授权的文件元数据
     * @return 调用方负责关闭的文件句柄
     */
    OpenedFile openDirect(FileInfo file);

    /**
     * 校验删除策略与外部业务引用后删除逻辑文件并递减物理对象引用计数
     * @param fileIds 待删除的逻辑文件主键列表
     */
    void delete(List<Long> fileIds);

    /**
     * 内部清理指定逻辑文件记录并递减物理对象引用计数，供定时任务清理草稿使用
     * @param files 已筛选的逻辑文件列表
     */
    void releaseInternal(List<FileInfo> files);
}
