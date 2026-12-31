package com.ymcloud.core.interceptor;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ymcloud.common.constant.CacheConstants;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.result.Result;
import com.ymcloud.common.utils.IpUtils;
import com.ymcloud.core.annotation.RateLimit;
import com.ymcloud.core.enums.LimitScope;
import com.ymcloud.core.security.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 基于 Redis Lua GCRA 算法的原子限流拦截器
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    /**
     * GCRA 平滑令牌桶 Lua 脚本：单 String Key 原子计数，返回 {allowed(1/0), retryAfterMs}
     */
    private static final DefaultRedisScript<List> GCRA_SCRIPT = createGcraScript();

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 在控制器执行前按声明顺序校验方法上的全部限流规则
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @param handler 匹配的处理对象
     * @return 允许继续执行返回 true，命中限流写入 429 响应并返回 false
     * @throws IOException 写入限流响应失败时抛出
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        Method method = handlerMethod.getMethod();
        RateLimit[] rules = method.getAnnotationsByType(RateLimit.class);
        if (rules.length == 0) {
            return true;
        }

        long nowMs = System.currentTimeMillis();
        for (RateLimit rule : rules) {
            if (rule.window() <= 0 || rule.max() <= 0) {
                continue;
            }
            String redisKey = buildRedisKey(handlerMethod, rule, request);
            long windowMs = rule.window() * 1000L;
            long retryAfterMs = tryAcquire(redisKey, windowMs, rule.max(), nowMs, rule.failClosed());
            if (retryAfterMs >= 0) {
                writeRejectedResponse(response, rule.message(), retryAfterMs);
                return false;
            }
        }
        return true;
    }

    /**
     * 执行 Redis Lua 脚本尝试消耗 1 个限流配额
     * @param redisKey 限流缓存键
     * @param windowMs 窗口毫秒数
     * @param maxPermits 窗口最大允许次数
     * @param nowMs 当前毫秒时间戳
     * @param failClosed Redis 异常时是否拒绝请求
     * @return 放行返回 -1；被拒绝返回建议等待毫秒数（>= 0）
     */
    long tryAcquire(String redisKey, long windowMs, int maxPermits, long nowMs, boolean failClosed) {
        try {
            @SuppressWarnings("unchecked")
            List<Object> result = stringRedisTemplate.execute(
                    GCRA_SCRIPT,
                    Collections.singletonList(redisKey),
                    String.valueOf(windowMs),
                    String.valueOf(maxPermits),
                    String.valueOf(nowMs)
            );
            if (result == null || result.size() < 2) {
                return failClosed ? windowMs : -1L;
            }
            long allowed = toLong(result.get(0));
            if (allowed == 1L) {
                return -1L;
            }
            return Math.max(0L, toLong(result.get(1)));
        } catch (DataAccessException e) {
            log.warn("限流检查访问 Redis 异常 key={} failClosed={}", redisKey, failClosed, e);
            return failClosed ? windowMs : -1L;
        }
    }

    /**
     * 组合规则键与主体维度生成 Redis Key
     * @param handlerMethod 当前处理方法
     * @param rule 限流注解配置
     * @param request 当前请求
     * @return 完整限流 Redis 键
     */
    String buildRedisKey(HandlerMethod handlerMethod, RateLimit rule, HttpServletRequest request) {
        String ruleKey = StrUtil.isNotBlank(rule.key())
                ? rule.key().trim()
                : handlerMethod.getBeanType().getSimpleName() + ":" + handlerMethod.getMethod().getName();
        String subject = resolveSubject(rule.scope(), request);
        return CacheConstants.RATE_LIMIT_KEY + ruleKey + ":" + subject;
    }

    /**
     * 按注解配置的主体维度解析统计标识
     * @param scope 限流主体类型
     * @param request 当前请求
     * @return 主体标识片段
     */
    String resolveSubject(LimitScope scope, HttpServletRequest request) {
        if (scope == LimitScope.GLOBAL) {
            return "global";
        }
        if (scope == LimitScope.IP) {
            return "ip:" + IpUtils.getIpAddr(request);
        }
        Long userId = SecurityUtils.getUserIdOrNull();
        if (userId != null) {
            return "user:" + userId;
        }
        return "ip:" + IpUtils.getIpAddr(request);
    }

    /**
     * 写出统一 JSON 格式的 429 限流响应并附带 Retry-After 头
     * @param response HTTP 响应对象
     * @param message 面向前端的提示文案
     * @param retryAfterMs 建议重试等待毫秒数
     * @throws IOException 写入响应体失败时抛出
     */
    private void writeRejectedResponse(HttpServletResponse response, String message, long retryAfterMs) throws IOException {
        long retryAfterSeconds = Math.max(1L, (retryAfterMs + 999L) / 1000L);
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        response.setStatus(HttpStatus.SUCCESS);
        response.setContentType("application/json");
        response.setCharacterEncoding("utf-8");
        String body = JSON.toJSONString(Result.fail().code(HttpStatus.TOO_MANY_REQUESTS).msg(message));
        response.getWriter().print(body);
    }

    /**
     * 将 Redis 脚本返回值统一转为长整型
     * @param value 脚本返回的单个元素
     * @return 长整型数值
     */
    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    /**
     * 构建确定性 GCRA 限流 Lua 脚本，所有时间与配额均采用精确整数运算
     * @return 可复用的脚本定义对象
     */
    private static DefaultRedisScript<List> createGcraScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setResultType(List.class);
        script.setScriptText("""
                local key = KEYS[1]
                local window_ms = tonumber(ARGV[1])
                local max_permits = tonumber(ARGV[2])
                local now_ms = tonumber(ARGV[3])

                local now_u = now_ms * max_permits
                local dvt_u = window_ms * (max_permits - 1)
                local stored = redis.call('GET', key)
                local tat_u = stored and tonumber(stored) or now_u

                if tat_u - dvt_u > now_u then
                    local retry_ms = math.ceil((tat_u - dvt_u - now_u) / max_permits)
                    return {0, retry_ms}
                end

                local new_tat_u = math.max(tat_u, now_u) + window_ms
                local ttl_ms = math.ceil((new_tat_u - now_u) / max_permits)
                if ttl_ms < 1 then
                    ttl_ms = 1
                end
                redis.call('SET', key, tostring(new_tat_u), 'PX', ttl_ms)
                return {1, 0}
                """);
        return script;
    }
}
