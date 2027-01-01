package com.ymcloud.web.service.file;

import com.ymcloud.pojo.bo.OpenedFile;
import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.dto.admin.ProblemCasePublishDTO;
import com.ymcloud.pojo.entity.ProblemCase;
import com.ymcloud.pojo.vo.admin.AdminFileVO;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;
import com.ymcloud.pojo.vo.admin.ProblemCaseListVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-19
 * @Description: 管理员分文件上传、乐观锁发布测试点以及 Worker 读取已发布数据
 */
public interface ProblemCaseService {

    /**
     * 查询管理员可编辑的测试点
     * @param problemId 题目主键
     * @return 清单及发布版本，未发布时版本为空
     */
    ProblemCaseListVO list(Long problemId);

    /**
     * 初始化单个测试数据文件的秒传探测或分片上传会话
     * @param problemId 题目主键
     * @param init 文件名、大小与完整 SHA-256 摘要
     * @return 秒传结果或分片会话参数
     */
    FileUploadInitVO initCaseFile(Long problemId, FileUploadInitDTO init);

    /**
     * 单请求直传不超过分片阈值的单个测试数据文件
     * @param problemId 题目主键
     * @param file 单个 .in 或 .out 文件
     * @return 已登记的文件信息
     */
    AdminFileVO uploadCaseFile(Long problemId, MultipartFile file);

    /**
     * 上传测试数据分片会话中的单个分片
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param chunk 分片内容
     * @return 已保存的分片回执
     */
    FileUploadPartVO uploadCasePart(Long problemId, Long sessionId, int partNumber, MultipartFile chunk);

    /**
     * 合并测试数据分片会话并返回已登记文件
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @return 合并完成的文件信息
     */
    AdminFileVO completeCaseFile(Long problemId, Long sessionId);

    /**
     * 中止未完成的测试数据分片上传会话
     * @param problemId 题目主键
     * @param sessionId 会话主键
     */
    void abortCaseFile(Long problemId, Long sessionId);

    /**
     * 按已上传测试文件主键批量发布或更新测试点清单
     * @param problemId 题目主键
     * @param request 编辑基线版本及成对测试点文件引用
     * @return 已提交的新版本
     */
    Long publish(Long problemId, ProblemCasePublishDTO request);

    /**
     * 移除选中的测试点，保留不可变文件供在途判题完成读取
     * @param problemId 题目主键
     * @param version 编辑基线
     * @param names 待移除的测试点名称
     * @return 已提交的版本
     */
    Long delete(Long problemId, Long version, List<String> names);

    /**
     * 获取当前发布记录
     * @param problemId 题目主键
     * @return 当前记录，尚未发布时为空
     */
    ProblemCase current(Long problemId);

    /**
     * 为已认证的 Worker 打开题目测试文件句柄
     * @param problemId 题目主键
     * @param fileId 不可变文件主键
     * @return 调用方负责关闭的文件句柄
     */
    OpenedFile openFile(Long problemId, Long fileId);

    /**
     * 打开管理员所管理题目的测试文件句柄
     * @param problemId 题目主键
     * @param fileId 不可变文件主键
     * @return 调用方负责关闭的文件句柄
     */
    OpenedFile openManagedFile(Long problemId, Long fileId);
}
