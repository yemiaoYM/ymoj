package com.ymcloud.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ymcloud.pojo.enums.JudgeStatus;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-12
 * @Description: 正式提交及自测共用的持久任务箱，保存所属用户、固定任务快照和最新结果
 */
@Data
@ToString(onlyExplicitlyIncluded = true)
public class JudgeDispatch {

    /**
     * 任务箱记录主键，同时用于分配新提交和自测编号
     */
    @TableId(type = IdType.AUTO)
    @ToString.Include
    private Long id;

    /**
     * 对应的正式提交或自测编号
     */
    @ToString.Include
    private Long submissionId;

    /**
     * 本次判题执行的唯一 UUID
     */
    @ToString.Include
    private String executionId;

    /**
     * 任务所属用户主键
     */
    private Long userId;

    /**
     * 评测策略，0 为正式提交，1 为在线自测
     */
    private Integer strategy;

    /**
     * 题目内部主键，自测可为空
     */
    private Long problemId;

    /**
     * 固定任务快照 JSON，包含私有源码
     */
    private String taskPayload;

    /**
     * 最新判题结果快照 JSON
     */
    private String resultPayload;

    /**
     * 任务箱投递状态，0 为待发布，1 为等待结果，2 为已完成
     */
    @ToString.Include
    private Integer dispatchState;

    /**
     * 当前业务判题状态
     */
    @ToString.Include
    private JudgeStatus status;

    /**
     * 已接收的最大结果阶段序号
     */
    private Integer lastResultSequence;

    /**
     * 已尝试发布到消息队列的次数
     */
    private Integer publishAttempts;

    /**
     * 结果等待超时后触发恢复的次数
     */
    private Integer recoveryAttempts;

    /**
     * 下一次发布或超时检查时间，使用 UTC
     */
    private LocalDateTime nextAttemptTime;

    /**
     * 首次确认发布到消息队列的时间，使用 UTC
     */
    private LocalDateTime publishedTime;

    /**
     * 本次任务的总截止时间，使用 UTC
     */
    private LocalDateTime deadlineTime;

    /**
     * 发布器短期租约令牌
     */
    private String leaseToken;

    /**
     * 发布器短期租约到期时间，使用 UTC
     */
    private LocalDateTime leaseUntil;

    /**
     * 记录创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 记录更新时间
     */
    private LocalDateTime updatedTime;
}
