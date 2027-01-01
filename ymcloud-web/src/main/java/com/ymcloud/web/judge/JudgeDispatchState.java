package com.ymcloud.web.judge;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-12
 * @Description: 持久任务箱状态；评测状态单独保存在 status 字段
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class JudgeDispatchState {

    /**
     * 已保存，等待发布或恢复
     */
    public static final int READY = 0;

    /**
     * 已发布或收到进度，等待后续结果
     */
    public static final int WAITING = 1;

    /**
     * 已保存终态，不得再发布或覆盖结果
     */
    public static final int COMPLETED = 2;
}
