package com.ymcloud.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @PackageName: com.ymcloud.core.annotation
 * @ClassName: RepeatSubmit
 * @Author: Yemiao
 * @CreateTime: 2025-09-07  00:45
 * @Description: 自定义注解防止同一主体短时间内重复提交相同请求
 */
@Inherited
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RepeatSubmit {

    /**
     * 间隔时间(ms)，小于此时间视为重复提交
     * @return 防重时间窗口毫秒数
     */
    int interval() default 5000;

    /**
     * 触发防重拦截时的提示消息
     * @return 提示文案
     */
    String message() default "请勿重复提交，请稍后再试";

    /**
     * 当参数校验失败或业务抛出异常时是否立即释放防重锁，便于用户修正后重试
     * @return true 表示未正常返回时释放锁
     */
    boolean unlockOnError() default true;
}
