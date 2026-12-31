package com.ymcloud.core.interceptor;

import com.alibaba.fastjson2.JSON;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RepeatSubmit;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.lang.reflect.Method;

/**
 * @PackageName: com.ymcloud.core.interceptor
 * @ClassName: RepeatSubmitInterceptor
 * @Author: Yemiao
 * @CreateTime: 2025-09-07  00:47
 * @Description: 防止重复提交拦截器基类，支持异常路径自动解锁
 */
@Component
public abstract class RepeatSubmitInterceptor implements HandlerInterceptor {

    private static final String REPEAT_SUCCEEDED_ATTR = RepeatSubmitInterceptor.class.getName() + ".SUCCEEDED";

    /**
     * 在控制器执行前校验是否为重复提交
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param handler 匹配的处理对象
     * @return 非重复请求返回 true，命中防重写入 409 响应并返回 false
     * @throws Exception 写入响应或校验过程异常时抛出
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (handler instanceof HandlerMethod handlerMethod) {
            Method method = handlerMethod.getMethod();
            RepeatSubmit annotation = method.getAnnotation(RepeatSubmit.class);
            if (annotation != null && this.isRepeatSubmit(request, annotation)) {
                String data = JSON.toJSONString(Result.fail().code(HttpStatus.CONFLICT).msg(annotation.message()));
                response.setStatus(HttpStatus.SUCCESS);
                response.setContentType("application/json");
                response.setCharacterEncoding("utf-8");
                response.getWriter().print(data);
                return false;
            }
        }
        return true;
    }

    /**
     * 仅当控制器正常返回未抛出异常时标记成功，供结束阶段判断是否保留防重锁
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param handler 匹配的处理对象
     * @param modelAndView 视图模型
     */
    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
        request.setAttribute(REPEAT_SUCCEEDED_ATTR, Boolean.TRUE);
    }

    /**
     * 请求结束时若控制器未正常完成且允许失败解锁，则清理本次防重锁
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param handler 匹配的处理对象
     * @param ex 未被全局异常处理器吸收的异常
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        boolean succeeded = ex == null && Boolean.TRUE.equals(request.getAttribute(REPEAT_SUCCEEDED_ATTR));
        if (!succeeded) {
            releaseOnFailure(request);
        }
    }

    /**
     * 验证是否重复提交，由子类实现具体占锁规则
     * @param request 请求信息
     * @param annotation 防重复注解参数
     * @return true 表示重复提交应当拦截
     */
    public abstract boolean isRepeatSubmit(HttpServletRequest request, RepeatSubmit annotation);

    /**
     * 当请求未正常完成时释放已占用的防重锁
     * @param request 请求信息
     */
    protected void releaseOnFailure(HttpServletRequest request) {
    }
}
