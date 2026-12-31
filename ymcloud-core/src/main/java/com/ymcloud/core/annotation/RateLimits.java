package com.ymcloud.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 重复声明多条 RateLimit 规则的容器注解
 */
@Inherited
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimits {

    /**
     * 按声明顺序依次校验的限流规则集合
     * @return 限流规则数组
     */
    RateLimit[] value();
}
