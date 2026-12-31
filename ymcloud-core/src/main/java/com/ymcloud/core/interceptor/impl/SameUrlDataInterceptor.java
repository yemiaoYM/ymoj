package com.ymcloud.core.interceptor.impl;

import com.alibaba.fastjson2.JSON;
import com.ymcloud.common.constant.CacheConstants;
import com.ymcloud.common.filter.RepeatedlyRequestWrapper;
import com.ymcloud.common.utils.IpUtils;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.core.interceptor.RepeatSubmitInterceptor;
import com.ymcloud.core.security.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/**
 * @PackageName: com.ymcloud.core.interceptor.impl
 * @ClassName: SameUrlDataInterceptor
 * @Author: Yemiao
 * @CreateTime: 2025-09-07  00:51
 * @Description: 基于主体隔离、SHA-256 请求摘要与 Redis 原子 SET NX 的防重提交实现
 */
@Slf4j
@Component
public class SameUrlDataInterceptor extends RepeatSubmitInterceptor {

    private static final String LOCK_KEY_ATTR = SameUrlDataInterceptor.class.getName() + ".LOCK_KEY";

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 原子占锁判断当前请求是否在防重窗口内重复提交
     * @param request HTTP 请求对象
     * @param annotation 防重注解配置
     * @return true 表示命中重复提交应当拦截，false 表示已占锁放行
     */
    @Override
    public boolean isRepeatSubmit(HttpServletRequest request, RepeatSubmit annotation) {
        if (annotation.interval() <= 0) {
            return false;
        }
        String cacheKey = buildCacheKey(request);
        try {
            Boolean acquired = stringRedisTemplate.opsForValue()
                    .setIfAbsent(cacheKey, "1", Duration.ofMillis(annotation.interval()));
            if (!Boolean.TRUE.equals(acquired)) {
                return true;
            }
            if (annotation.unlockOnError()) {
                request.setAttribute(LOCK_KEY_ATTR, cacheKey);
            }
            return false;
        } catch (DataAccessException e) {
            log.warn("防重提交访问 Redis 异常 key={}", cacheKey, e);
            return false;
        }
    }

    /**
     * 当请求因参数校验或业务异常未能正常返回时，立即删除本次占用的防重键
     * @param request HTTP 请求对象
     */
    @Override
    protected void releaseOnFailure(HttpServletRequest request) {
        Object attr = request.getAttribute(LOCK_KEY_ATTR);
        if (!(attr instanceof String cacheKey)) {
            return;
        }
        request.removeAttribute(LOCK_KEY_ATTR);
        try {
            stringRedisTemplate.delete(cacheKey);
        } catch (DataAccessException e) {
            log.warn("释放失败请求防重锁异常 key={}", cacheKey, e);
        }
    }

    /**
     * 结合主体标识与请求摘要生成防重 Redis Key，不存储裸 Token 或请求体原文
     * @param request HTTP 请求对象
     * @return 完整防重缓存键
     */
    String buildCacheKey(HttpServletRequest request) {
        Long userId = SecurityUtils.getUserIdOrNull();
        String subject = userId != null
                ? "user:" + userId
                : "ip:" + IpUtils.getIpAddr(request);
        String fingerprint = digestRequest(request);
        return CacheConstants.REPEAT_SUBMIT_KEY + subject + ":" + fingerprint;
    }

    /**
     * 对请求方法、URI 及规范化请求参数计算 SHA-256 摘要
     * @param request HTTP 请求对象
     * @return 64 位小写十六进制摘要
     */
    private String digestRequest(HttpServletRequest request) {
        MessageDigest digest = sha256();
        digest.update(request.getMethod().getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');
        digest.update(request.getRequestURI().getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');

        byte[] bodyBytes = null;
        if (request instanceof RepeatedlyRequestWrapper repeatedlyRequest) {
            bodyBytes = repeatedlyRequest.getBodyBytes();
        }
        if (bodyBytes != null && bodyBytes.length > 0) {
            digest.update(bodyBytes);
        }
        Map<String, String[]> params = request.getParameterMap();
        if (params != null && !params.isEmpty()) {
            digest.update((byte) '\n');
            Map<String, String[]> sorted = new TreeMap<>(params);
            digest.update(JSON.toJSONBytes(sorted));
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * 获取当前线程可用的 SHA-256 摘要器
     * @return SHA-256 MessageDigest 实例
     */
    private MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JVM 缺少 SHA-256 算法", e);
        }
    }
}
