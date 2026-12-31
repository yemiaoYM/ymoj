package com.ymcloud.core.enums;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 接口限流统计主体维度
 */
public enum LimitScope {
    /**
     * 按已认证用户 ID 限流，未登录时回退至客户端真实 IP
     */
    USER,

    /**
     * 按客户端真实 IP 限流，适用于登录、注册、验证码等匿名入口
     */
    IP,

    /**
     * 已登录按用户 ID、匿名按客户端真实 IP 限流，兼顾校园网同出口 IP 场景
     */
    USER_OR_IP,

    /**
     * 接口全局共享同一配额，用于保护判题机、邮件或验证码等稀缺全局资源
     */
    GLOBAL
}
