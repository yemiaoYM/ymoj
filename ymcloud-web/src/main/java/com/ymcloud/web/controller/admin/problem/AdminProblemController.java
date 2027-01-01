package com.ymcloud.web.controller.admin.problem;

import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RateLimit;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.core.enums.LimitScope;
import com.ymcloud.core.security.utils.SecurityUtils;
import com.ymcloud.pojo.bo.ImageUploadBO;
import com.ymcloud.pojo.bo.OpenedFile;
import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.dto.admin.ProblemCasePublishDTO;
import com.ymcloud.pojo.dto.admin.ProblemDTO;
import com.ymcloud.pojo.dto.admin.SpjCompileDTO;
import com.ymcloud.pojo.entity.Problem;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.pojo.query.admin.AdminProblemPageQuery;
import com.ymcloud.pojo.vo.admin.AdminFileVO;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;
import com.ymcloud.pojo.vo.admin.ProblemCaseListVO;
import com.ymcloud.pojo.vo.admin.ProblemVO;
import com.ymcloud.pojo.vo.admin.SpjCompileVO;
import com.ymcloud.pojo.vo.common.PageVO;
import com.ymcloud.web.service.admin.AdminProblemService;
import com.ymcloud.web.service.file.ImageService;
import com.ymcloud.web.service.file.ProblemCaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import java.io.IOException;
import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-09-21  21:26
 * @Description: 管理端题目、校验器编译预检及测试数据管理控制器
 */
@RestController
@RequestMapping("/admin/problem")
public class AdminProblemController {

    @Autowired
    private AdminProblemService adminProblemService;

    @Autowired
    private ProblemCaseService problemCases;

    @Autowired
    private ImageService imageService;

    /**
     * 上传题目正文草稿图片
     * @param file 待校验的原始图片
     * @param problemId 已有业务主键，新建时为空
     * @return 十进制文件主键
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping("/image")
    public Result<Long> uploadProblemImage(@RequestParam("file") MultipartFile file,
                                           @RequestParam(value = "problemId", required = false) Long problemId) {
        ImageUploadBO bo = ImageUploadBO.builder()
                .bizType(FileBizType.PROBLEM)
                .bizId(problemId)
                .uploaderId(SecurityUtils.getUserId())
                .build();
        Long fileId = imageService.upload(file, bo);
        return Result.ok(fileId);
    }

    /**
     * 在保存前校验管理员编写的 SPJ 或交互器源码，不在 Web 执行代码
     * @param request 校验器或交互器语言与源码
     * @return 编译结果
     */
    @RateLimit(key = "admin:spj:compile", window = 60, max = 6, scope = LimitScope.USER, message = "编译检查请求过于频繁，请稍后再试")
    @RepeatSubmit(interval = 3000, message = "请勿重复提交编译检查")
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping("/spj/compile")
    public Result<SpjCompileVO> compileSpj(@Validated @RequestBody SpjCompileDTO request) {
        return Result.ok(adminProblemService.compileSpj(request));
    }

    /**
     * 查询题目列表
     * @param pageQuery 查询条件
     * @return 题目列表
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @GetMapping("/list")
    public Result<PageVO<Problem>> queryList(@Validated AdminProblemPageQuery pageQuery) {
        return Result.ok(adminProblemService.queryList(pageQuery));
    }

    /**
     * 根据主键查询题目详情
     * @param id 题目主键
     * @return 题目信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @GetMapping("/{id}")
    public Result<ProblemVO> getProblemById(@PathVariable("id") Long id) {
        return Result.ok(adminProblemService.getProblemById(id));
    }

    /**
     * 校验自定义展示 ID 及题目信息后新增题目
     * @param problemDTO 题目信息，展示 ID 为 1～15 位字母、数字或下划线
     * @return 新增题目的展示 ID
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交新增题目请求")
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping
    public Result<String> addProblem(@RequestBody @Validated(ProblemDTO.Create.class) ProblemDTO problemDTO) {
        return Result.ok(adminProblemService.addProblem(problemDTO));
    }

    /**
     * 修改题目
     * @param id 题目主键
     * @param problemDTO 题目信息
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PutMapping("/{id}")
    public Result<Void> updateProblem(@PathVariable("id") Long id, @Validated @RequestBody ProblemDTO problemDTO) {
        adminProblemService.updateProblem(id, problemDTO);
        return Result.ok();
    }

    /**
     * 根据主键列表删除题目
     * @param ids 题目主键列表
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @DeleteMapping("/{ids}")
    public Result<Void> deleteProblemById(@PathVariable("ids") List<Long> ids) {
        adminProblemService.deleteProblemById(ids);
        return Result.ok();
    }

    /**
     * 修改题目可见性
     * @param id 题目主键
     * @param visibility 可见性：1=公开，2=私有
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PutMapping("/{id}/visibility")
    public Result<Void> updateProblemVisibility(@PathVariable("id") Long id, @RequestParam("visibility") Integer visibility) {
        adminProblemService.updateProblemVisibility(id, visibility);
        return Result.ok();
    }

    /**
     * 获取题目的所有测试样例文件列表
     * @param problemId 题目主键
     * @return 测试样例文件列表及版本
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @GetMapping("/{problemId}/testcases")
    public Result<ProblemCaseListVO> getTestCaseFiles(@PathVariable("problemId") Long problemId) {
        return Result.ok(problemCases.list(problemId));
    }

    /**
     * 初始化单个测试数据文件的秒传探测或分片上传会话
     * @param problemId 题目主键
     * @param request 文件名、大小及 SHA-256 摘要
     * @return 秒传结果或分片会话参数
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping("/{problemId}/testcases/files/init")
    public Result<FileUploadInitVO> initTestCaseFile(@PathVariable("problemId") Long problemId,
                                                     @Validated @RequestBody FileUploadInitDTO request) {
        return Result.ok(problemCases.initCaseFile(problemId, request));
    }

    /**
     * 单请求直传不超过分片阈值的单个测试数据文件
     * @param problemId 题目主键
     * @param file 单个 .in 或 .out 文件
     * @return 已登记的文件信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping("/{problemId}/testcases/files/upload")
    public Result<AdminFileVO> uploadTestCaseSingleFile(@PathVariable("problemId") Long problemId,
                                                        @RequestParam("file") MultipartFile file) {
        return Result.ok(problemCases.uploadCaseFile(problemId, file));
    }

    /**
     * 上传测试数据分片会话中的单个分片
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param file 分片文件内容
     * @return 分片上传回执
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PutMapping("/{problemId}/testcases/files/{sessionId}/parts/{partNumber}")
    public Result<FileUploadPartVO> uploadTestCasePart(@PathVariable("problemId") Long problemId,
                                                       @PathVariable("sessionId") Long sessionId,
                                                       @PathVariable("partNumber") int partNumber,
                                                       @RequestParam("file") MultipartFile file) {
        return Result.ok(problemCases.uploadCasePart(problemId, sessionId, partNumber, file));
    }

    /**
     * 合并测试数据分片会话并返回已登记文件
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @return 已登记的文件信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping("/{problemId}/testcases/files/{sessionId}/complete")
    public Result<AdminFileVO> completeTestCaseFile(@PathVariable("problemId") Long problemId,
                                                    @PathVariable("sessionId") Long sessionId) {
        return Result.ok(problemCases.completeCaseFile(problemId, sessionId));
    }

    /**
     * 主动中止测试数据分片上传会话
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @DeleteMapping("/{problemId}/testcases/files/{sessionId}")
    public Result<Void> abortTestCaseFile(@PathVariable("problemId") Long problemId,
                                          @PathVariable("sessionId") Long sessionId) {
        problemCases.abortCaseFile(problemId, sessionId);
        return Result.ok();
    }

    /**
     * 按已上传测试文件主键批量发布或更新测试点清单
     * @param problemId 题目主键
     * @param request 编辑基线及成对测试点文件引用
     * @return 发布成功的清单版本
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @PostMapping("/{problemId}/testcases/publish")
    public Result<Long> publishTestCases(@PathVariable("problemId") Long problemId,
                                         @Validated @RequestBody ProblemCasePublishDTO request) {
        return Result.ok(problemCases.publish(problemId, request));
    }

    /**
     * 下载测试样例文件
     * @param problemId 题目主键
     * @param fileId 清单中的文件主键
     * @return 文件资源
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @GetMapping("/{problemId}/testcases/download")
    public ResponseEntity<Resource> downloadTestCaseFile(@PathVariable("problemId") Long problemId,
                                                         @RequestParam("fileId") Long fileId) {
        OpenedFile opened = problemCases.openManagedFile(problemId, fileId);
        try {
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(opened.getFile().getFileSize())
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(new InputStreamResource(opened.getStream()));
        } catch (RuntimeException e) {
            closeQuietly(opened);
            throw e;
        }
    }

    /**
     * 删除测试样例文件（支持单个或批量）
     * @param problemId 题目主键
     * @param version 客户端编辑基线
     * @param names 测试点名称列表
     * @return 发布成功的清单版本
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN')")
    @DeleteMapping("/{problemId}/testcases")
    public Result<Long> deleteTestCaseFiles(@PathVariable("problemId") Long problemId,
                                            @RequestParam("version") Long version,
                                            @RequestBody List<String> names) {
        return Result.ok(problemCases.delete(problemId, version, names));
    }

    /**
     * 响应构建异常时安全释放已打开的对象流
     * @param opened 文件句柄
     */
    private static void closeQuietly(OpenedFile opened) {
        try {
            opened.close();
        } catch (IOException ignored) {
            // 保留原始响应组装异常
        }
    }
}
