package com.ymcloud.web.controller.admin.storage;

import com.ymcloud.common.result.Result;
import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.query.admin.AdminFilePageQuery;
import com.ymcloud.pojo.vo.admin.AdminFileVO;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;
import com.ymcloud.pojo.vo.common.PageVO;
import com.ymcloud.web.service.admin.AdminFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 后台通用文件管理、去重秒传与分片断点续传接口
 */
@RestController
@RequestMapping("/admin/file")
public class AdminFileController {

    @Autowired
    private AdminFileService service;

    /**
     * 按权限范围分页查询文件
     * @param query 分页及文件筛选条件
     * @return 当前用户可见的文件分页
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @GetMapping("/list")
    public Result<PageVO<AdminFileVO>> list(@Validated AdminFilePageQuery query) {
        return Result.ok(service.queryList(query));
    }

    /**
     * 单请求上传后台通用文件
     * @param file 管理员选择的文件
     * @return 已登记的文件信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PostMapping("/upload")
    public Result<AdminFileVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(service.upload(file));
    }

    /**
     * 初始化秒传探测、断点续传或新建分片上传会话
     * @param request 文件名、大小与完整 SHA-256 摘要
     * @return 秒传结果或分片上传会话信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PostMapping("/upload/init")
    public Result<FileUploadInitVO> initUpload(@Validated @RequestBody FileUploadInitDTO request) {
        return Result.ok(service.initUpload(request));
    }

    /**
     * 上传通用文件分片会话中的单个分片
     * @param sessionId 会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param file 分片文件内容
     * @return 分片上传回执
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PutMapping("/upload/{sessionId}/parts/{partNumber}")
    public Result<FileUploadPartVO> uploadPart(@PathVariable("sessionId") Long sessionId,
                                               @PathVariable("partNumber") int partNumber,
                                               @RequestParam("file") MultipartFile file) {
        return Result.ok(service.uploadPart(sessionId, partNumber, file));
    }

    /**
     * 合并通用文件分片会话并返回已登记文件
     * @param sessionId 会话主键
     * @return 已登记的文件信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PostMapping("/upload/{sessionId}/complete")
    public Result<AdminFileVO> completeUpload(@PathVariable("sessionId") Long sessionId) {
        return Result.ok(service.completeUpload(sessionId));
    }

    /**
     * 主动中止通用文件分片上传会话
     * @param sessionId 会话主键
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @DeleteMapping("/upload/{sessionId}")
    public Result<Void> abortUpload(@PathVariable("sessionId") Long sessionId) {
        service.abortUpload(sessionId);
        return Result.ok();
    }

    /**
     * 按文件权限和业务关联约束删除文件
     * @param fileIds 一个或多个文件主键，多个主键以逗号分隔
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @DeleteMapping("/{fileIds}")
    public Result<Void> delete(@PathVariable("fileIds") List<Long> fileIds) {
        service.delete(fileIds);
        return Result.ok();
    }
}
