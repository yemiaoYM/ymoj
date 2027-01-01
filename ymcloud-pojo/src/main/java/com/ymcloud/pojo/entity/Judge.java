package com.ymcloud.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.Version;
import com.ymcloud.pojo.enums.JudgeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-30
 * @Description: 本站判题提交记录，诊断输出仅包含显式允许的字段
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class Judge {

    /**
     * 提交主键
     */
    @TableId(type = IdType.AUTO)
    @ToString.Include
    private Long id;

    /**
     * 题目内部主键
     */
    @ToString.Include
    private Long problemId;

    /**
     * 当前执行标识，历史记录可为空
     */
    @ToString.Include
    private String executionId;

    /**
     * 展示题目标题
     */
    private String problemTitle;

    /**
     * 题目展示编号或比赛题号
     */
    private String displayId;

    /**
     * 提交用户主键
     */
    private Long userId;

    /**
     * 提交用户名
     */
    private String username;

    /**
     * 提交使用的编程语言
     */
    private String language;

    /**
     * 私有提交源码，不参与诊断输出
     */
    private String code;

    /**
     * 源码字符长度
     */
    private Integer codeLength;

    /**
     * 当前判题状态
     */
    @ToString.Include
    private JudgeStatus status;

    /**
     * ACM 模式为空，OI 模式为 0～100
     */
    private Integer score;

    /**
     * 墙钟运行时间，单位为毫秒
     */
    private Long time;

    /**
     * 峰值内存，单位为 KiB
     */
    private Long memory;

    /**
     * 有界编译诊断或安全系统提示
     */
    private String errorMessage;

    /**
     * 是否公开代码分享
     */
    private Boolean share;

    /**
     * 是否为人工改判结果，0 为自动判题，1 为人工改判
     */
    private Integer isManual;

    /**
     * 所属比赛主键，0 表示普通练习
     */
    private Long contestId;

    /**
     * 比赛题目关联主键，普通练习为 0
     */
    private Long contestProblemId;

    /**
     * 处理本次提交的判题节点标识
     */
    private String judgeServer;

    /**
     * 提交来源 IP
     */
    private String ip;

    /**
     * 乐观锁版本号
     */
    @Version
    private Integer version;

    /**
     * 提交创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 记录更新时间
     */
    private LocalDateTime updatedTime;
}
