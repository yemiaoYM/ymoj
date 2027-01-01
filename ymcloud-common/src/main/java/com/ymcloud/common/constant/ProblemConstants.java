package com.ymcloud.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-23  12:35
 * @Description: 题目常用常量
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProblemConstants {

    /**
     * 普通判题方式
     */
    public static final String JUDGE_MODE_DEFAULT = "default";

    /**
     * 特殊判题方式
     */
    public static final String JUDGE_MODE_SPJ = "spj";

    /**
     * 交互判题方式
     */
    public static final String JUDGE_MODE_INTERACTIVE = "interactive";

    /**
     * 可见公开
     */
    public static final int PUBLIC = 1;

    /**
     * 私有题目
     */
    public static final int PRIVATE = 2;

    /**
     * 比赛专用题目
     */
    public static final int CONTEST_PROBLEM = 3;

    /**
     * 题目测试样例展示
     */
    public static final Integer CASE_SHOW = 1;

    /**
     * 测试用例最大文件大小，单位为字节
     */
    public static final long MAX_TEST_CASE_FILE_SIZE = 50L * 1024 * 1024;
}
