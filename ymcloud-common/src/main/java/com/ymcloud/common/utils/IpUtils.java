package com.ymcloud.common.utils;

import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-19  12:08
 * @Description: 获取客户端真实 IP 工具类，防止客户端伪造转发头绕过限流与风控
 */
public class IpUtils {

    private static final String UNKNOWN = "unknown";
    private static final String LOOPBACK_V4 = "127.0.0.1";

    /**
     * 获取当前请求线程的客户端 IP
     * @return 客户端 IP，无法解析时返回 unknown
     */
    public static String getIpAddr() {
        return getIpAddr(ServletUtils.getRequest());
    }

    /**
     * 解析请求的客户端真实 IP
     * 仅当直连来源属于本机或内网可信代理时才采信转发头，优先使用代理覆写的 X-Real-IP，
     * 回退 X-Forwarded-For 时取最右侧非空节点以防客户端伪造左侧头值
     * @param request HTTP 请求对象
     * @return 客户端真实 IP，无法解析时返回 unknown
     */
    public static String getIpAddr(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        String remoteAddr = normalizeIp(request.getRemoteAddr());
        if (remoteAddr == null) {
            return UNKNOWN;
        }
        if (!isTrustedProxy(remoteAddr)) {
            return remoteAddr;
        }

        String realIp = normalizeIp(request.getHeader("X-Real-IP"));
        if (isValidIpLiteral(realIp)) {
            return realIp;
        }

        String forwarded = extractRightmostForwardedIp(request.getHeader("X-Forwarded-For"));
        if (forwarded != null) {
            return forwarded;
        }

        return remoteAddr;
    }

    /**
     * 从多级反向代理头中提取最右侧有效 IP，避免客户端伪造最左侧地址
     * @param headerValue X-Forwarded-For 请求头原值
     * @return 最右侧合法 IP 字面量，不存在时返回 null
     */
    public static String extractRightmostForwardedIp(String headerValue) {
        if (StrUtil.isBlank(headerValue)) {
            return null;
        }
        String[] parts = headerValue.split(",");
        for (int i = parts.length - 1; i >= 0; i--) {
            String candidate = normalizeIp(parts[i]);
            if (isValidIpLiteral(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * 检测给定字符串是否为未知
     * @param checkString 被检测的字符串
     * @return 为空或为 unknown 时返回 true
     */
    public static boolean isUnknown(String checkString) {
        return StrUtil.isBlank(checkString) || UNKNOWN.equalsIgnoreCase(checkString.trim());
    }

    /**
     * 规范化 IP 字面量，统一回环地址并剔除端口或 IPv6 区域后缀
     * @param rawIp 原始 IP 字符串
     * @return 规范化后的 IP，未知或为空时返回 null
     */
    private static String normalizeIp(String rawIp) {
        if (isUnknown(rawIp)) {
            return null;
        }
        String ip = rawIp.trim();
        if (ip.length() > 64) {
            return null;
        }
        if (ip.startsWith("[") && ip.contains("]")) {
            ip = ip.substring(1, ip.indexOf(']'));
        }
        int zoneIndex = ip.indexOf('%');
        if (zoneIndex > 0) {
            ip = ip.substring(0, zoneIndex);
        }
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return LOOPBACK_V4;
        }
        return ip;
    }

    /**
     * 基于纯字面量判断直连对端是否属于本机或内网可信代理，不触发 DNS 解析
     * @param ip 已规范化的直连对端 IP
     * @return 属于本机回环或内网地址时返回 true
     */
    static boolean isTrustedProxy(String ip) {
        if (StrUtil.isBlank(ip)) {
            return false;
        }
        if (LOOPBACK_V4.equals(ip)) {
            return true;
        }
        if (ip.indexOf(':') >= 0) {
            String lower = ip.toLowerCase(Locale.ROOT);
            return lower.startsWith("fe80:") || lower.startsWith("fc") || lower.startsWith("fd");
        }
        try {
            return NetUtil.isInnerIP(ip);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 校验字符串是否为合法 IPv4 或 IPv6 字面量，拒绝主机名与非法注入字符
     * @param ip 已规范化的候选 IP
     * @return 合法 IP 字面量返回 true
     */
    static boolean isValidIpLiteral(String ip) {
        if (StrUtil.isBlank(ip)) {
            return false;
        }
        if (ip.indexOf(':') >= 0) {
            boolean hasColon = false;
            for (int i = 0; i < ip.length(); i++) {
                char c = ip.charAt(i);
                if (c == ':') {
                    hasColon = true;
                } else if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F') || c == '.')) {
                    return false;
                }
            }
            return hasColon;
        }
        String[] segments = ip.split("\\.", -1);
        if (segments.length != 4) {
            return false;
        }
        for (String segment : segments) {
            if (segment.isEmpty() || segment.length() > 3) {
                return false;
            }
            int value = 0;
            for (int i = 0; i < segment.length(); i++) {
                char c = segment.charAt(i);
                if (c < '0' || c > '9') {
                    return false;
                }
                value = value * 10 + (c - '0');
            }
            if (value > 255) {
                return false;
            }
        }
        return true;
    }

    /**
     * 获取本地主机名
     * @return 本地主机名
     */
    public static String getHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "未知";
        }
    }

    /**
     * 获取本地主机 IP
     * @return 本地 IP 地址
     */
    public static String getHostIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return LOOPBACK_V4;
        }
    }
}
