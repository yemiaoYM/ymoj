package com.ymcloud.judge.strategy;

import com.ymcloud.judge.config.WorkerProperties;
import com.ymcloud.judge.constant.JudgeConstants;
import com.ymcloud.judge.data.TestDataCache;
import com.ymcloud.judge.exception.CompileException;
import com.ymcloud.judge.gojudge.GoJudgeCapacityException;
import com.ymcloud.judge.gojudge.GoJudgeExecutor;
import com.ymcloud.judge.gojudge.GoJudgeTaskSession;
import com.ymcloud.pojo.bo.judge.JudgeCaseResult;
import com.ymcloud.pojo.bo.judge.JudgeResult;
import com.ymcloud.pojo.bo.judge.JudgeTask;
import com.ymcloud.pojo.enums.JudgeStatus;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-06
 * @Description: Worker 执行边界：使用固定数据快照完成普通、SPJ 与交互判题，不访问业务数据库
 */
@Slf4j
@Component
public class JudgeRun {

    @Autowired
    private GoJudgeExecutor executor;

    @Autowired
    private TestDataCache cache;

    @Autowired
    private WorkerProperties properties;

    /**
     * 使用本次开跑时的清单完成判题，发布进度、保存终态并释放资源
     * @param task 已通过入口校验的任务
     * @param progress 进度发布回调，失败应向上传播
     * @return 本次执行的终态结果
     * @throws IOException 传输、数据或资源清理失败，交任务边界有限恢复
     */
    public JudgeResult execute(JudgeTask task, Consumer<JudgeResult> progress) throws IOException {
        long started = System.nanoTime();
        log.debug("开始执行判题 execution={} submission={} problem={} strategy={} judgeMode={} language={}",
                task.getExecutionId(),
                task.getSubmissionId(),
                task.getProblemId(),
                task.getStrategy(),
                task.getJudgeMode(),
                task.getLanguage());
        boolean interactive = JudgeConstants.JUDGE_MODE_INTERACTIVE.equals(task.getJudgeMode());
        TestDataCache.Lease lease = null;
        GoJudgeTaskSession session = null;
        JudgeResult result = result(task, JudgeStatus.STATUS_PENDING, false);
        try {
            checkDeadline(task);
            String capacityFailure = executor.capacityFailure(task);
            if (capacityFailure != null) {
                return systemFailure(task, capacityFailure);
            }
            session = executor.openTask(task);
            List<CaseSource> cases = new ArrayList<>();
            if (Objects.equals(task.getStrategy(), JudgeConstants.TEST_JUDGE)) {
                cases.add(new CaseSource(
                        1,
                        () -> inline(task.getInput()),
                        () -> inline(task.getExpectedOutput())));
            } else {
                lease = cache.acquire(task.getProblemId());
                for (TestDataCache.CachedCase testCase : lease.entries()) {
                    cases.add(new CaseSource(testCase.id(), testCase::openInput, testCase::openOutput));
                }
            }
            if (cases.isEmpty()) {
                throw new IOException("当前题目没有可执行的测试点");
            }
            log.debug("判题数据准备完成 execution={} cases={} elapsedMs={}",
                    task.getExecutionId(),
                    cases.size(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
            checkDeadline(task);
            progress.accept(result(task, JudgeStatus.STATUS_COMPILING, false));
            long compileStarted = System.nanoTime();
            GoJudgeExecutor.PreparedProgram program = executor.compile(session);
            GoJudgeExecutor.PreparedProgram checker = null;
            if (task.getSpj() != null) {
                try {
                    checker = executor.compileSpj(session, task.getSpj());
                } catch (CompileException e) {
                    log.warn("校验或交互程序编译失败 execution={} judgeMode={} cause={}",
                            task.getExecutionId(), task.getJudgeMode(), e.getClass().getSimpleName());
                    return systemFailure(task, interactive
                            ? "交互程序编译失败，请联系题目管理员"
                            : "SPJ 编译失败，请联系题目管理员");
                }
            }
            log.debug("代码编译完成 execution={} elapsedMs={}", task.getExecutionId(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - compileStarted));
            progress.accept(result(task, JudgeStatus.STATUS_JUDGING, false));
            List<JudgeCaseResult> results = new ArrayList<>(cases.size());
            long maxTime = 0;
            long maxMemory = 0;
            for (CaseSource source : cases) {
                checkDeadline(task);
                JudgeCaseResult current = executeCase(task, source, session, program, checker, interactive);
                if (current.getStatus() == JudgeStatus.STATUS_SYSTEM_ERROR) {
                    return systemFailure(task, interactive
                            ? "交互程序运行失败，请联系题目管理员"
                            : "SPJ 校验程序运行失败，请联系题目管理员");
                }
                results.add(current);
                maxTime = Math.max(maxTime, current.getTime());
                maxMemory = Math.max(maxMemory, current.getMemory());
            }
            result.setTestCaseResults(results);
            result.setTime(maxTime);
            result.setMemory(maxMemory);
            score(result, task.getMode());
        } catch (GoJudgeCapacityException e) {
            result.setStatus(JudgeStatus.STATUS_SYSTEM_ERROR);
            result.setErrorMessage(e.getMessage());
            result.setScore(Objects.equals(task.getMode(), JudgeConstants.OI) ? 0 : null);
        } catch (CompileException e) {
            result.setStatus(JudgeStatus.STATUS_COMPILE_ERROR);
            result.setErrorMessage(e.getMessage());
            result.setScore(Objects.equals(task.getMode(), JudgeConstants.OI) ? 0 : null);
        } finally {
            boolean interrupted = Thread.interrupted();
            try {
                if (lease != null) {
                    try {
                        lease.close();
                    } catch (IOException e) {
                        log.warn("释放本次数据缓存失败 execution={} cause={}",
                                task.getExecutionId(), e.getClass().getSimpleName());
                    }
                }
            } finally {
                try {
                    if (session != null) {
                        session.close();
                    }
                } finally {
                    if (interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
        result.setTerminal(true);
        result.setSequence(3);
        result.setEmittedAtEpochMs(System.currentTimeMillis());
        log.debug("判题执行完成 execution={} status={} score={} timeMs={} memoryKiB={} elapsedMs={}",
                task.getExecutionId(), result.getStatus(), result.getScore(), result.getTime(), result.getMemory(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        return result;
    }

    /**
     * 按当前任务身份生成安全系统错误终态，不复用其他执行的结果
     * @param task 当前任务快照
     * @param message 可向用户展示的安全提示
     * @return 系统错误终态，ACM 模式得分为 null，OI 模式为 0
     */
    public JudgeResult systemFailure(JudgeTask task, String message) {
        JudgeResult result = result(task, JudgeStatus.STATUS_SYSTEM_ERROR, true);
        result.setScore(Objects.equals(task.getMode(), JudgeConstants.OI) ? 0 : null);
        result.setErrorMessage(message);
        return result;
    }

    /**
     * 生成带固定身份的结果骨架，进度与终态使用约定序号
     * @param task 当前任务快照
     * @param status 业务判题状态
     * @param terminal 是否为终态
     * @return 包含执行身份和 Worker 标识的结果
     */
    public JudgeResult result(JudgeTask task, JudgeStatus status, boolean terminal) {
        JudgeResult result = new JudgeResult();
        result.setExecutionId(task.getExecutionId());
        result.setSubmissionId(task.getSubmissionId());
        result.setProblemId(task.getProblemId());
        result.setStrategy(task.getStrategy());
        result.setWorkerId(properties.getId());
        result.setTerminal(terminal);
        if (terminal) {
            result.setSequence(3);
        } else {
            result.setSequence(status == JudgeStatus.STATUS_COMPILING ? 1 : 2);
        }
        result.setStatus(status);
        result.setEmittedAtEpochMs(System.currentTimeMillis());
        result.setTime(0L);
        result.setMemory(0L);
        return result;
    }

    /**
     * 按 ACM 或 OI/IOI 测试点计分规则汇总结果
     * ACM 模式得分统一为 null，OI/IOI 模式根据各测试点得分四舍五入汇总为 0～100
     * @param result 包含非空测试点列表的结果，原地更新状态和分数
     * @param mode 评分协议，0=ACM，1=测试点计分
     */
    static void score(JudgeResult result, int mode) {
        List<JudgeCaseResult> cases = result.getTestCaseResults();
        if (mode == JudgeConstants.OI) {
            long totalCaseScore = 0;
            int accepted = 0;
            for (JudgeCaseResult testCase : cases) {
                if (testCase.getStatus() == JudgeStatus.STATUS_ACCEPTED) {
                    accepted++;
                }
                int caseScore = testCase.getScore() != null
                        ? testCase.getScore()
                        : (testCase.getStatus() == JudgeStatus.STATUS_ACCEPTED ? 100 : 0);
                totalCaseScore += caseScore;
            }
            int overallScore = (int) Math.min(100L, Math.max(0L, Math.round(totalCaseScore / (double) cases.size())));
            result.setScore(overallScore);
            if (accepted == cases.size()) {
                result.setStatus(JudgeStatus.STATUS_ACCEPTED);
            } else if (overallScore > 0) {
                result.setStatus(JudgeStatus.STATUS_PARTIAL_ACCEPTED);
            } else {
                JudgeStatus failure = JudgeStatus.STATUS_WRONG_ANSWER;
                for (JudgeCaseResult testCase : cases) {
                    if (testCase.getStatus() != JudgeStatus.STATUS_ACCEPTED
                            && testCase.getStatus() != JudgeStatus.STATUS_PARTIAL_ACCEPTED) {
                        failure = testCase.getStatus();
                        break;
                    }
                }
                result.setStatus(failure);
            }
            return;
        }
        result.setStatus(JudgeStatus.STATUS_ACCEPTED);
        result.setScore(null);
        for (JudgeCaseResult testCase : cases) {
            if (testCase.getStatus() != JudgeStatus.STATUS_ACCEPTED) {
                result.setStatus(testCase.getStatus());
                break;
            }
        }
    }

    /**
     * 按判题方式执行单个测试点，SPJ 复用已上传输入文件，交互模式并发拉起双方管道
     * @param task 当前任务快照
     * @param source 当前测试点输入和答案来源
     * @param session 当前沙箱会话
     * @param program 已编译选手程序
     * @param checker 校验器或交互器产物，普通判题为 null
     * @param interactive 是否为交互判题
     * @return 测试点判定、分数及资源统计
     * @throws IOException 输入、执行或答案完整性校验失败
     */
    private JudgeCaseResult executeCase(JudgeTask task, CaseSource source, GoJudgeTaskSession session,
                                        GoJudgeExecutor.PreparedProgram program,
                                        GoJudgeExecutor.PreparedProgram checker,
                                        boolean interactive) throws IOException {
        long started = System.nanoTime();
        JudgeCaseResult result = new JudgeCaseResult();
        result.setJudgeId(task.getSubmissionId());
        result.setCaseIndex(source.getId());
        int caseScore = 0;
        if (interactive) {
            try (InputStream input = source.getInput().open();
                 InputStream expected = source.getOutput().open()) {
                GoJudgeExecutor.InteractiveResult run = executor.runInteractive(session, program, checker, input, expected);
                result.setTime(run.getTimeMillis());
                result.setMemory(run.getMemoryKiB());
                result.setStatus(run.getStatus());
                result.setErrorMessage(run.getErrorMessage());
                caseScore = run.getScore();
            }
        } else {
            String inputId;
            try (InputStream input = source.getInput().open()) {
                inputId = session.upload(input, "stdin");
            }
            try {
                GoJudgeExecutor.ExecutionResult run = executor.run(session, program, inputId);
                result.setTime(run.getTimeMillis());
                result.setMemory(run.getMemoryKiB());
                result.setStatus(run.getStatus());
                result.setErrorMessage(run.getErrorMessage());
                if (Objects.equals(task.getStrategy(), JudgeConstants.TEST_JUDGE)) {
                    result.setOutput(run.getStdout());
                }
                try {
                    if (run.getStatus() == JudgeStatus.STATUS_ACCEPTED) {
                        try (InputStream expected = source.getOutput().open()) {
                            if (checker == null) {
                                try (InputStream actual = session.openFile(run.getStdoutFileId())) {
                                    boolean matched = OutputComparator.matches(expected, actual);
                                    result.setStatus(matched ? JudgeStatus.STATUS_ACCEPTED : JudgeStatus.STATUS_WRONG_ANSWER);
                                    caseScore = matched ? 100 : 0;
                                }
                            } else {
                                GoJudgeExecutor.CheckerResult verdict = executor.check(
                                        session, checker, inputId, expected, run.getStdoutFileId(), task.getMode());
                                result.setStatus(verdict.getStatus());
                                caseScore = verdict.getScore();
                            }
                        }
                    }
                } finally {
                    if (run.getStdoutFileId() != null) {
                        session.release(run.getStdoutFileId());
                    }
                }
            } finally {
                session.release(inputId);
            }
        }
        result.setScore(Objects.equals(task.getMode(), JudgeConstants.OI) ? caseScore : null);
        log.debug("测试点执行完成 execution={} case={} status={} timeMs={} memoryKiB={} elapsedMs={}",
                task.getExecutionId(),
                source.getId(),
                result.getStatus(),
                result.getTime(),
                result.getMemory(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        return result;
    }

    /**
     * 将有界自测文本转换为 UTF-8 流
     * @param value 自测文本，null 按空串处理
     * @return 由调用方关闭的内存流
     */
    private static InputStream inline(String value) {
        return new ByteArrayInputStream((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 在阶段边界检查任务截止和租约中断
     * @param task 当前任务快照
     * @throws IOException 任务到期或线程被中断
     */
    private static void checkDeadline(JudgeTask task) throws IOException {
        if (task.getDeadlineEpochMs() <= System.currentTimeMillis() || Thread.currentThread().isInterrupted()) {
            throw new IOException("任务超过总截止时间或失去执行租约");
        }
    }

    /**
     * 供当前执行使用的测试点及其输入输出流来源
     */
    @Value
    private static class CaseSource {

        /**
         * 从 1 开始的测试点序号
         */
        int id;

        /**
         * 测试点输入流来源
         */
        StreamSource input;

        /**
         * 预期输出流来源
         */
        StreamSource output;
    }

    @FunctionalInterface
    private interface StreamSource {

        /**
         * 按需打开当前测试点数据，调用方负责关闭
         * @return 输入或答案流
         * @throws IOException 数据无法打开或验证失败
         */
        InputStream open() throws IOException;
    }
}
