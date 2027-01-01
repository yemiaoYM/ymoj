package com.ymcloud.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-26  13:50
 * @Description: 判题请求数据传输对象
 */
@Data
public class JudgeDTO {

    /**
     * 是否为比赛提交
     */
    @NotNull(message = "需指定是否为比赛提交")
    private Boolean isContest;

    /**
     * 所属比赛主键，普通提交可为空
     */
    private Long contestId;

    /**
     * 题目展示标识，比赛提交时为比赛内题目展示号
     */
    @NotBlank(message = "题目编号不能为空")
    private String problemId;

    /**
     * 编程语言名称
     */
    @NotBlank(message = "编程语言不能为空")
    private String language;

    /**
     * 用户提交的源代码，属于私有内容，不参与日志输出
     */
    @NotBlank(message = "代码不能为空")
    @Size(min = 5, max = 65535, message = "代码长度必须在5到65535个字符之间")
    @ToString.Exclude
    private String code;
}
