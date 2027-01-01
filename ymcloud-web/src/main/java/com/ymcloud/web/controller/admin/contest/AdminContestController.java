package com.ymcloud.web.controller.admin.contest;

import com.ymcloud.common.constant.FileConstants;
import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RateLimit;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.core.enums.LimitScope;
import com.ymcloud.core.security.utils.SecurityUtils;
import com.ymcloud.pojo.bo.ImageUploadBO;
import com.ymcloud.pojo.dto.admin.CloneContestDTO;
import com.ymcloud.pojo.dto.admin.ContestDTO;
import com.ymcloud.pojo.dto.admin.ContestUserBatchDTO;
import com.ymcloud.pojo.entity.Contest;
import com.ymcloud.pojo.entity.Problem;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.pojo.query.admin.AdminContestPageQuery;
import com.ymcloud.pojo.query.admin.AdminContestUserPageQuery;
import com.ymcloud.pojo.query.admin.AdminProblemPageQuery;
import com.ymcloud.pojo.vo.admin.AdminContestVO;
import com.ymcloud.pojo.vo.admin.ContestProblemTableVO;
import com.ymcloud.pojo.vo.admin.ContestUserBatchResultVO;
import com.ymcloud.pojo.vo.admin.ContestUserTableVO;
import com.ymcloud.pojo.vo.common.PageVO;
import com.ymcloud.web.service.admin.AdminContestService;
import com.ymcloud.web.service.file.ImageService;
import lombok.extern.slf4j.Slf4j;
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
 * @CreateTime: 2025-09-24  19:07
 * @Description: 管理端比赛控制器
 */
@Slf4j
@RestController
@RequestMapping("/admin/contest")
public class AdminContestController {

    @Autowired
    private AdminContestService adminContestService;

    @Autowired
    private ImageService imageService;

    /**
     * 上传比赛正文草稿图片
     * @param file 待校验的原始图片
     * @param contestId 比赛id
     * @return 十进制文件主键
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PostMapping("/description/image")
    public Result<Long> uploadDescriptionImage(@RequestParam("file") MultipartFile file,
                                               @RequestParam(value = "contestId",required = false) Long contestId) {
        ImageUploadBO bo = ImageUploadBO.builder()
                .bizType(FileBizType.CONTEST)
                .bizId(contestId)
                .uploaderId(SecurityUtils.getUserId())
                .build();
        Long fileId = imageService.upload(file, bo);
        return Result.ok(fileId);
    }

    /**
     * 上传比赛封面，文件保存后仍需另行保存比赛
     * @param file 图片文件
     * @return 已登记文件的公开地址
     */
    @PostMapping("/image")
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    public Result<String> uploadContest(@RequestParam("file") MultipartFile file) {
        log.info("上传比赛封面");
        Long fileId = imageService.upload(file);
        return Result.ok(FileConstants.PUBLIC_URL_PREFIX + fileId);
    }

    /**
     * 查询比赛列表
     * @param pageQuery 查询条件
     * @return 比赛列表
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @GetMapping("/list")
    public Result<PageVO<Contest>> queryList(@Validated AdminContestPageQuery pageQuery) {
        log.info("查询比赛列表:{}", pageQuery);
        PageVO<Contest> page = adminContestService.queryList(pageQuery);
        return Result.ok(page);
    }

    /**
     * 根据ID查询比赛详情
     * @param id 比赛ID
     * @return 比赛信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @GetMapping("/{id}")
    public Result<AdminContestVO> getContestById(@PathVariable("id") Long id) {
        log.info("根据ID查询比赛:{}", id);
        AdminContestVO contest = adminContestService.getContestById(id);
        return Result.ok(contest);
    }

    /**
     * 新增比赛
     * @param contestDTO 比赛信息
     * @return 操作结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交新增比赛请求")
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PostMapping
    public Result<Void> addContest(@RequestBody @Validated ContestDTO contestDTO) {
        log.info("新增比赛");
        adminContestService.addContest(contestDTO);
        return Result.ok();
    }

    /**
     * 修改比赛
     * @param id 比赛ID
     * @param contestDTO 比赛信息
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PutMapping("/{id}")
    public Result<Void> updateContest(@PathVariable("id") Long id, @Validated @RequestBody ContestDTO contestDTO) {
        log.info("修改比赛: id={}", id);
        adminContestService.updateContest(id, contestDTO);
        return Result.ok();
    }

    /**
     * 根据ID删除比赛
     * @param ids 比赛ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @DeleteMapping("/{ids}")
    public Result<Void> deleteContestById(@PathVariable("ids") List<Long> ids) {
        log.info("根据ID删除比赛:{}", ids);
        adminContestService.deleteContestById(ids);
        return Result.ok();
    }

    /**
     * 修改比赛可见性
     * @param id 比赛ID
     * @param visibility 可见性：0=公开，1=密码，2=私有
     * @param password 密码（密码比赛时必填）
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PutMapping("/{id}/visibility")
    public Result<Void> updateContestVisibility(@PathVariable("id") Long id, 
                                                @RequestParam("visibility") Integer visibility,
                                                @RequestParam(value = "password", required = false) String password) {
        log.info("修改比赛可见性: id={}, visibility={}, hasPassword={}", id, visibility, password != null);
        adminContestService.updateContestVisibility(id, visibility, password);
        return Result.ok();
    }

    /**
     * 克隆比赛
     * @param id 源比赛ID
     * @param request 新比赛标题、访问类型、密码和时间
     * @return 操作结果
     */
    @RateLimit(key = "admin:contest:clone", window = 60, max = 10, scope = LimitScope.USER, message = "克隆比赛过于频繁，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交克隆比赛请求")
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PostMapping("/{id}/clone")
    public Result<Void> cloneContest(@PathVariable("id") Long id,
                                     @RequestBody @Validated CloneContestDTO request) {
        log.info("克隆比赛: id={}", id);
        adminContestService.cloneContest(id, request);
        return Result.ok();
    }

    /**
     * 获取比赛题目列表
     * @param contestId 比赛ID
     * @return 比赛题目列表
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @GetMapping("/{contestId}/problems")
    public Result<List<ContestProblemTableVO>> getContestProblems(@PathVariable("contestId") Long contestId) {
        log.info("获取比赛题目列表: contestId={}", contestId);
        List<ContestProblemTableVO> problems = adminContestService.getContestProblems(contestId);
        return Result.ok(problems);
    }

    /**
     * 获取可添加到比赛的题目列表（包括公开和私有题目）
     * @param contestId 比赛ID
     * @param pageQuery 查询条件
     * @return 可添加的题目列表
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @GetMapping("/{contestId}/available-problems")
    public Result<PageVO<Problem>> getAvailableProblems(@PathVariable("contestId") Long contestId,
                                                        @Validated AdminProblemPageQuery pageQuery) {
        log.info("获取可添加题目列表: contestId={}, query={}", contestId, pageQuery);
        PageVO<Problem> problems = adminContestService.getAvailableProblems(contestId, pageQuery);
        return Result.ok(problems);
    }

    /**
     * 批量添加题目
     * 仅普通比赛触发原题专属状态
     * @param contestId 比赛ID
     * @param problemIds 题目ID列表
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PostMapping("/{contestId}/problems/{problemIds}")
    public Result<Void> addProblemsToContest(@PathVariable("contestId") Long contestId,
                                             @PathVariable("problemIds") List<Long> problemIds) {
        log.info("批量添加题目到比赛: contestId={}, problemIds={}", contestId, problemIds);
        adminContestService.addProblemsToContest(contestId, problemIds);
        return Result.ok();
    }

    /**
     * 更新比赛题目的标题和气球颜色，不接受展示 ID 修改
     * @param contestId 比赛ID
     * @param problemId 比赛题目关联 ID
     * @param displayTitle 在比赛中显示的题目标题
     * @param color 气球颜色
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PutMapping("/{contestId}/problems/{problemId}")
    public Result<Void> updateContestProblem(@PathVariable("contestId") Long contestId,
                                             @PathVariable("problemId") Long problemId,
                                             @RequestParam("displayTitle") String displayTitle,
                                             @RequestParam("color") String color) {
        log.info("更新比赛题目信息: contestId={}, problemId={}", contestId, problemId);
        adminContestService.updateContestProblem(contestId, problemId, displayTitle, color);
        return Result.ok();
    }

    /**
     * 从比赛中移除题目
     * 仅普通比赛按剩余引用释放专属状态
     * @param contestId 比赛ID
     * @param problemIds 题目IDs
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @DeleteMapping("/{contestId}/problems/{problemIds}")
    public Result<Void> removeContestProblem(@PathVariable("contestId") Long contestId,
                                             @PathVariable("problemIds") List<Long> problemIds) {
        log.info("从比赛中移除题目: contestId={}, problemId={}", contestId, problemIds);
        adminContestService.removeContestProblem(contestId, problemIds);
        return Result.ok();
    }

    /**
     * 保存比赛题目顺序
     * @param contestId 比赛 ID
     * @param ids 完整的有序比赛题目关联 ID
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PutMapping("/{contestId}/problem-order")
    public Result<Void> reorderProblems(@PathVariable("contestId") Long contestId,
                                        @RequestBody List<Long> ids) {
        log.info("调整比赛题目顺序: contestId={}", contestId);
        adminContestService.reorderProblems(contestId, ids);
        return Result.ok();
    }

    /**
     * 分页查询比赛参赛人员列表
     * @param contestId 比赛 ID
     * @param pageQuery 检索关键词及分页参数
     * @return 参赛人员分页列表
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @GetMapping("/{contestId}/users")
    public Result<PageVO<ContestUserTableVO>> getContestUsers(@PathVariable("contestId") Long contestId,
                                                              @Validated AdminContestUserPageQuery pageQuery) {
        return Result.ok(adminContestService.getContestUsers(contestId, pageQuery));
    }

    /**
     * 批量添加比赛参赛人员
     * @param contestId 比赛 ID
     * @param request 待添加的用户名列表
     * @return 本次新增数量以及跳过和未找到的用户名清单
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @PostMapping("/{contestId}/users")
    public Result<ContestUserBatchResultVO> addContestUsers(@PathVariable("contestId") Long contestId,
                                                            @Validated @RequestBody ContestUserBatchDTO request) {
        return Result.ok(adminContestService.addContestUsers(contestId, request));
    }

    /**
     * 批量移除比赛参赛人员，仅收回参赛资格并保留已有提交与榜单记录
     * @param contestId 比赛 ID
     * @param userIds 待移除的用户 ID 列表
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN', 'CONTEST_ADMIN')")
    @DeleteMapping("/{contestId}/users/{userIds}")
    public Result<Void> removeContestUsers(@PathVariable("contestId") Long contestId,
                                           @PathVariable("userIds") List<Long> userIds) {
        adminContestService.removeContestUsers(contestId, userIds);
        return Result.ok();
    }

}
