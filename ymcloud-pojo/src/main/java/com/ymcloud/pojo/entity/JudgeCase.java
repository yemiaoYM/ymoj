package com.ymcloud.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ymcloud.pojo.enums.JudgeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-04
 * @Description: 评测测试点结果记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JudgeCase {

    /**
     * 测试点记录主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属正式提交主键
     */
    private Long judgeId;

    /**
     * 测试点在本次评测中的顺序编号，从 1 开始
     */
    private Integer caseIndex;

    /**
     * 测试点判题状态
     */
    private JudgeStatus status;

    /**
     * 墙钟运行耗时，单位为毫秒
     */
    private Long time;

    /**
     * 峰值运行内存，单位为 KiB
     */
    private Long memory;

    /**
     * 该测试点得分，ACM 模式为空，OI 模式为 0～100
     */
    private Integer score;

    /**
     * 测试点输出预览，不参与诊断输出
     */
    @ToString.Exclude
    private String output;

    /**
     * 测试点运行诊断信息，不参与诊断输出
     */
    @ToString.Exclude
    private String errorMessage;

    /**
     * 记录创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 记录更新时间
     */
    private LocalDateTime updatedTime;
}
