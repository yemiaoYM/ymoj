package com.ymcloud.judge.listeners;

import com.ymcloud.judge.constant.JudgeConstants;
import com.ymcloud.pojo.bo.judge.JudgeTask;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-12
 * @Description: 校验判题消息的执行身份、期限、资源、判题方式与数据快照
 */
@Component
public class WorkerTaskValidator {

    /**
     * 为独立消息入口建立任务校验边界
     * @param task 不可信任务契约
     */
    public void validate(JudgeTask task) {
        validateIdentity(task);
        validateDeadline(task);
        validateExecutionLimits(task);
        validateLanguage(task.getLanguage());
        validateData(task);
        validateJudgeMode(task);
    }

    /**
     * 校验任务的执行身份和计分策略
     * @param task 待检查任务
     */
    private void validateIdentity(JudgeTask task) {
        if (task == null || task.getExecutionId() == null
                || !UUID.fromString(task.getExecutionId()).toString().equals(task.getExecutionId())
                || task.getSubmissionId() == null || task.getSubmissionId() <= 0
                || task.getStrategy() == null
                || (task.getStrategy() != JudgeConstants.DEFAULT_JUDGE
                && task.getStrategy() != JudgeConstants.TEST_JUDGE)
                || task.getMode() == null
                || (task.getMode() != JudgeConstants.ACM && task.getMode() != JudgeConstants.OI)) {
            throw new IllegalArgumentException("判题任务身份或协议无效");
        }
    }

    /**
     * 校验创建时间、总截止及允许时长
     * @param task 待检查任务
     */
    private void validateDeadline(JudgeTask task) {
        if (task.getSubmittedAtEpochMs() == null || task.getDeadlineEpochMs() == null
                || task.getSubmittedAtEpochMs() <= 0 || task.getDeadlineEpochMs() <= 0
                || task.getSubmittedAtEpochMs() > System.currentTimeMillis() + JudgeConstants.MAX_CLOCK_SKEW_MILLIS
                || task.getDeadlineEpochMs() <= task.getSubmittedAtEpochMs()
                || task.getDeadlineEpochMs() - task.getSubmittedAtEpochMs() > JudgeConstants.MAX_TASK_DURATION_MILLIS) {
            throw new IllegalArgumentException("判题任务截止时间无效");
        }
        // 已过期任务仍进入恢复分支，发送终态或死信，避免永久滞留
    }

    /**
     * 校验源码大小及执行资源限制
     * @param task 待检查任务
     */
    private void validateExecutionLimits(JudgeTask task) {
        if (task.getCode() == null || task.getCode().length() > 256 * 1024
                || task.getTimeLimit() == null || task.getTimeLimit() < 1 || task.getTimeLimit() > 60000
                || task.getMemoryLimit() == null || task.getMemoryLimit() < 1024
                || task.getMemoryLimit() > 2 * 1024 * 1024L) {
            throw new IllegalArgumentException("判题代码或资源限制无效");
        }
    }

    /**
     * 只接受 Worker 工具链支持的本站语言
     * @param language 待检查语言快照
     */
    private void validateLanguage(String language) {
        if (language == null || !JudgeConstants.SUPPORTED_LANGUAGES.contains(language)) {
            throw new IllegalArgumentException("判题语言配置无效");
        }
    }

    /**
     * 区分有界自测输入与正式评测的题目编号
     * @param task 待检查任务
     */
    private void validateData(JudgeTask task) {
        if (task.getStrategy() == JudgeConstants.DEFAULT_JUDGE) {
            if (task.getProblemId() == null || task.getProblemId() <= 0) {
                throw new IllegalArgumentException("正式评测缺少有效题目 ID");
            }
            return;
        }
        if (task.getInput() == null || task.getExpectedOutput() == null
                || task.getInput().length() > 1024 * 1024
                || task.getExpectedOutput().length() > 1024 * 1024) {
            throw new IllegalArgumentException("自测输入或输出无效或过大");
        }
    }

    /**
     * 校验判题方式及对应的校验器或交互器快照约束
     * @param task 待检查任务
     */
    private void validateJudgeMode(JudgeTask task) {
        String judgeMode = task.getJudgeMode();
        if (judgeMode == null || !JudgeConstants.SUPPORTED_JUDGE_MODES.contains(judgeMode)) {
            throw new IllegalArgumentException("判题方式无效");
        }
        if (JudgeConstants.JUDGE_MODE_DEFAULT.equals(judgeMode)) {
            if (task.getSpj() != null) {
                throw new IllegalArgumentException("普通判题不允许携带 SPJ 或交互程序");
            }
            return;
        }
        if (task.getStrategy() != JudgeConstants.DEFAULT_JUDGE || task.getSpj() == null) {
            throw new IllegalArgumentException("特殊判题与交互判题仅支持正式评测且必须携带程序快照");
        }
        task.getSpj().validate();
    }
}
