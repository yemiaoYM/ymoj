package com.ymcloud.pojo.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-06
 * @Description: 管理员提交的 SPJ 或交互程序编译检查参数
 */
@Data
public class SpjCompileDTO {

    /**
     * 校验或交互程序编译语言，当前仅支持 C++
     */
    @NotBlank(message = "请选择程序语言")
    @Pattern(regexp = "C\\+\\+", message = "testlib 校验或交互程序仅支持 C++")
    private String language;

    /**
     * 校验或交互程序源码，不参与日志输出
     */
    @NotBlank(message = "请输入程序源码")
    @Size(max = 65535, message = "程序源码不能超过65535个字符")
    @ToString.Exclude
    private String code;
}
