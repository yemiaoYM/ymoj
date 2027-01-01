package com.ymcloud.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-03  16:59
 * @Description: 自测请求数据传输对象
 */
@Data
public class TestJudgeDTO {

    /**
     * 编程语言名称
     */
    @NotBlank(message = "编程语言不能为空")
    private String language;

    /**
     * 用户自测源码，属于私有内容，不参与日志输出
     */
    @NotBlank(message = "代码不能为空")
    @Size(min = 5, max = 65535, message = "代码长度必须在5到65535个字符之间")
    @ToString.Exclude
    private String code;

    /**
     * 用户自定义输入，可为空，不参与日志输出
     */
    @Size(max = 1000, message = "用户输入长度不能超过1000个字符")
    @ToString.Exclude
    private String input;

    /**
     * 用户期望输出，可为空，不参与日志输出
     */
    @Size(max = 1000, message = "期望输出长度不能超过1000个字符")
    @ToString.Exclude
    private String expectedOutput;
}
