package com.ymcloud.web.config;

import com.ymcloud.core.interceptor.RateLimitInterceptor;
import com.ymcloud.core.interceptor.RepeatSubmitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @PackageName: com.ymcloud.web.config
 * @ClassName: WebConfig
 * @Author: Yemiao
 * @CreateTime: 2025-08-02  15:58
 * @Description: WebMvc配置，按先限流后防重顺序注册公共拦截器
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private RepeatSubmitInterceptor repeatSubmitInterceptor;

    /**
     * 注册限流与防重拦截器，排除仅供内网 Worker 调用的内部端点
     * @param registry Spring MVC 拦截器注册器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/internal/**");
        registry.addInterceptor(repeatSubmitInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/internal/**");
    }

}
