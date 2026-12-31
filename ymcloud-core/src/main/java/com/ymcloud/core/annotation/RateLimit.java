package com.ymcloud.core.annotation;

import com.ymcloud.core.enums.LimitScope;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 接口访问限流注解，支持在同一方法叠加多条窗口或维度规则
 */
@Inherited
@Repeatable(RateLimits.class)
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * 限流规则标识，留空时默认使用"类名:方法名"
     * @return 规则键名
     */
    String key() default "";

    /**
     * 限流时间窗口，单位为秒
     * @return 窗口秒数，必须大于 0
     */
    int window() default 60;

    /**
     * 单个时间窗口内允许通过的最大请求数
     * @return 最大请求数，必须大于 0
     */
    int max() default 60;

    /**
     * 限流主体维度
     * @return 统计主体类型
     */
    LimitScope scope() default LimitScope.USER_OR_IP;

    /**
     * Redis 异常时是否拒绝放行；邮件发送等高滥用风险接口可设为 true
     * @return true 表示异常时拒绝，false 表示告警后放行
     */
    boolean failClosed() default false;

    /**
     * 触发限流时返回给前端的提示消息
     * @return 提示文案
     */
    String message() default "请求过于频繁，请稍后再试";
}
