package com.ymcloud.web.controller.oj;

import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RateLimit;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.core.enums.LimitScope;
import com.ymcloud.pojo.dto.JudgeDTO;
import com.ymcloud.pojo.dto.TestJudgeDTO;
import com.ymcloud.pojo.vo.oj.JudgeResultVO;
import com.ymcloud.web.service.oj.JudgeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-09-14
 * @Description: 正式提交、自测及状态查询入口
 */
@RestController
@RequestMapping("/judge")
public class JudgeController {

    @Autowired
    private JudgeService judgeService;

    /**
     * 提交正式评测任务
     * @param judgeDTO 评测请求参数
     * @return 正式提交编号
     */
    @RateLimit(key = "judge:submit:burst", window = 3, max = 1, scope = LimitScope.USER, message = "提交过于频繁，请 3 秒后再试")
    @RateLimit(key = "judge:submit:min", window = 60, max = 15, scope = LimitScope.USER, message = "每分钟提交次数过多，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交相同代码")
    @PostMapping("/submit")
    public Result<Long> judge(@Validated @RequestBody JudgeDTO judgeDTO) {
        return Result.ok(judgeService.submitJudge(judgeDTO)).msg("评测提交成功");
    }

    /**
     * 提交在线自测任务
     * @param testJudgeDTO 自测请求参数
     * @return 自测提交编号
     */
    @RateLimit(key = "judge:test:burst", window = 3, max = 1, scope = LimitScope.USER, message = "自测过于频繁，请 3 秒后再试")
    @RateLimit(key = "judge:test:min", window = 60, max = 20, scope = LimitScope.USER, message = "每分钟自测次数过多，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交相同自测代码")
    @PostMapping("/test")
    public Result<Long> test(@Validated @RequestBody TestJudgeDTO testJudgeDTO) {
        return Result.ok(judgeService.testJudge(testJudgeDTO)).msg("自测提交成功");
    }

    /**
     * 轮询查询评测状态
     * @param submissionId 正式提交或自测编号
     * @return 评测状态视图
     */
    @RateLimit(key = "judge:status", window = 60, max = 120, scope = LimitScope.USER, message = "查询评测状态过于频繁，请稍后再试")
    @GetMapping("/status")
    public Result<JudgeResultVO> getStatus(@RequestParam(value = "submissionId") Long submissionId) {
        return Result.ok(judgeService.getStatus(submissionId));
    }
}
