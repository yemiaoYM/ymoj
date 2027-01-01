package com.ymcloud.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-26  01:17
 * @Description: 评测常用常量
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class JudgeConstants {

    /**
     * Worker 调用内部数据接口的身份请求头
     */
    public static final String SERVICE_TOKEN_HEADER = "X-Judge-Worker-Token";

    /**
     * 从提交到截止的最大任务时长，包含排队、编译和全部测试点，单位为毫秒
     */
    public static final long MAX_TASK_DURATION_MILLIS = 60 * 60 * 1000L;

    /**
     * SPJ 编译预检的消息有效期和调用方等待时限，单位为毫秒
     */
    public static final long SPJ_COMPILE_TIMEOUT_MILLIS = 45000;

    /**
     * 普通练习提交不属于任何比赛
     */
    public static final long PRACTICE_CONTEST_ID = 0L;

    /**
     * 正式提交评测策略
     */
    public static final Integer DEFAULT_JUDGE = 0;

    /**
     * 在线自测评测策略
     */
    public static final Integer TEST_JUDGE = 1;

    /**
     * ACM 计分模式
     */
    public static final Integer ACM = 0;

    /**
     * OI / IOI 按测试点计分模式
     */
    public static final Integer OI = 1;

    /**
     * 本地评测机标识
     */
    public static final String LOCAL_JUDGE_SERVER = "LocalJudgeServer";

    /**
     * 判题 Worker 工具链支持的本站语言集合
     */
    public static final Set<String> SUPPORTED_LANGUAGES = Set.of("Java", "C", "C++", "Python");
}
