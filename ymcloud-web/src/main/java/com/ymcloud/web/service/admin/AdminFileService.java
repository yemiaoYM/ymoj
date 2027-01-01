package com.ymcloud.web.service.admin;

import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.query.admin.AdminFilePageQuery;
import com.ymcloud.pojo.vo.admin.AdminFileVO;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;
import com.ymcloud.pojo.vo.common.PageVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 后台文件列表、直传、分片断点续传及安全删除的业务入口
 */
public interface AdminFileService {

    /**
     * 按当前用户权限过滤后分页查询文件
     * @param query 已校验的分页和筛选参数
     * @return 可见文件及分页总数
     */
    PageVO<AdminFileVO> queryList(AdminFilePageQuery query);

    /**
     * 将通用文件单请求上传到默认存储并登记当前用户
     * @param file 管理员选择的文件
     * @return 已登记的文件信息
     */
    AdminFileVO upload(MultipartFile file);

    /**
     * 初始化后台通用文件秒传探测或分片上传会话
     * @param init 文件名、大小与完整 SHA-256 摘要
     * @return 秒传结果或分片会话参数
     */
    FileUploadInitVO initUpload(FileUploadInitDTO init);

    /**
     * 上传通用文件分片会话中的单个分片
     * @param sessionId 会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param chunk 分片文件内容
     * @return 已保存的分片回执
     */
    FileUploadPartVO uploadPart(Long sessionId, int partNumber, MultipartFile chunk);

    /**
     * 合并后台通用文件分片并返回已登记文件视图
     * @param sessionId 会话主键
     * @return 合并完成的文件视图
     */
    AdminFileVO completeUpload(Long sessionId);

    /**
     * 主动中止未完成的后台通用文件分片会话
     * @param sessionId 会话主键
     */
    void abortUpload(Long sessionId);

    /**
     * 删除当前用户可管理的普通文件
     * @param ids 一个或多个文件主键
     */
    void delete(List<Long> ids);
}
