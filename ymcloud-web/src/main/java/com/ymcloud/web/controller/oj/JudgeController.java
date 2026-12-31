package com.ymcloud.web.controller.oj;

import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RateLimit;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.core.enums.LimitScope;
import com.ymcloud.pojo.dto.JudgeDTO;
import com.ymcloud.pojo.dto.TestJudgeDTO;
import com.ymcloud.pojo.vo.oj.JudgeResultVO;
import com.ymcloud.web.service.oj.JudgeService;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@RequestMapping("/judge")
public class JudgeController {

    @Autowired
    private JudgeService judgeService;

    /**
     * 提交评测
     *
     * @param judgeDTO 评测请求
     * @return 提交编号ID
     */
    @RateLimit(key = "judge:submit:burst", window = 3, max = 1, scope = LimitScope.USER, message = "提交过于频繁，请 3 秒后再试")
    @RateLimit(key = "judge:submit:min", window = 60, max = 15, scope = LimitScope.USER, message = "每分钟提交次数过多，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交相同代码")
    @PostMapping("/submit")
    public Result<Long> judge(@Validated @RequestBody JudgeDTO judgeDTO) {
        Long submissionId = judgeService.submitJudge(judgeDTO);
        log.info("评测提交成功，提交编号：{}", submissionId);
        return Result.ok(submissionId).msg("评测提交成功");
    }

    /**
     * 自测提交
     *
     * @param testJudgeDTO 评测请求
     * @return 提交编号ID
     */
    @RateLimit(key = "judge:test:burst", window = 3, max = 1, scope = LimitScope.USER, message = "自测过于频繁，请 3 秒后再试")
    @RateLimit(key = "judge:test:min", window = 60, max = 20, scope = LimitScope.USER, message = "每分钟自测次数过多，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交相同自测代码")
    @PostMapping("/test")
    public Result<Long> test(@Validated @RequestBody TestJudgeDTO testJudgeDTO) {
        Long submissionId = judgeService.testJudge(testJudgeDTO);
        log.info("自测提交成功，提交编号：{}", submissionId);
        return Result.ok(submissionId).msg("自测提交成功");
    }

    /**
     * 定时评测轮询查询
     *
     * @param submissionId 提交id
     * @return 评测结果
     */
    @RateLimit(key = "judge:status", window = 60, max = 120, scope = LimitScope.USER, message = "查询评测状态过于频繁，请稍后再试")
    @GetMapping("/status")
    public Result<JudgeResultVO> getStatus(@RequestParam(value = "submissionId") Long submissionId) {
        log.debug("查询评测状态，提交编号：{}", submissionId);
        JudgeResultVO result = judgeService.getStatus(submissionId);
        return Result.ok(result);
    }
}
