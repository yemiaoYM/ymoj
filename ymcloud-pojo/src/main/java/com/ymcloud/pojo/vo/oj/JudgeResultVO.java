package com.ymcloud.pojo.vo.oj;

import com.ymcloud.pojo.enums.JudgeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-12  18:56
 * @Description: 评测状态轮询响应视图
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JudgeResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 评测状态
     */
    private JudgeStatus status;

    /**
     * 墙钟运行时间，单位为毫秒
     */
    private Long time;

    /**
     * 峰值运行内存，单位为 KiB
     */
    private Long memory;

    /**
     * 用户输入，仅在自测模式下返回
     */
    @ToString.Exclude
    private String input;

    /**
     * 程序输出预览，仅在自测模式下返回
     */
    @ToString.Exclude
    private String output;

    /**
     * 期望输出，仅在自测模式下返回
     */
    @ToString.Exclude
    private String expectedOutput;

    /**
     * 编译诊断或安全错误提示
     */
    @ToString.Exclude
    private String errorMessage;
}
