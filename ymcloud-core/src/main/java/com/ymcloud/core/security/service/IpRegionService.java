package com.ymcloud.core.security.service;

import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.lionsoul.ip2region.service.Config;
import org.lionsoul.ip2region.service.InvalidConfigException;
import org.lionsoul.ip2region.service.Ip2Region;
import org.lionsoul.ip2region.xdb.InetAddressException;
import org.lionsoul.ip2region.xdb.XdbException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 基于 ip2region 离线库的 IP 归属地解析服务
 */
@Slf4j
@Component
public class IpRegionService {

    /**
     * 未知归属地默认返回值
     */
    public static final String UNKNOWN = "XX XX";

    /**
     * 内网地址返回值
     */
    public static final String INTRANET = "内网IP";

    /**
     * 随应用打包的 IPv4 离线库类路径
     */
    private static final String V4_XDB_CLASSPATH = "ip2region/ip2region_v4.xdb";

    /**
     * 1 MiB 分片缓冲，避免默认 50 MiB 分片在启动加载阶段产生巨型瞬时堆分配
     */
    private static final int CACHE_SLICE_BYTES = 1024 * 1024;

    private volatile Ip2Region ip2Region;

    /**
     * 启动时将 IPv4 离线库一次性加载到只读内存缓存
     * 不落盘临时文件、不持有文件句柄且原生支持多线程并发查询
     */
    @PostConstruct
    public void init() {
        ClassPathResource resource = new ClassPathResource(V4_XDB_CLASSPATH);
        if (!resource.exists()) {
            log.error("离线 IP 库不存在，登录归属地查询已降级: {}", V4_XDB_CLASSPATH);
            return;
        }
        try (InputStream inputStream = resource.getInputStream()) {
            Config v4Config = Config.custom()
                    .setCachePolicy(Config.BufferCache)
                    .setCacheSliceBytes(CACHE_SLICE_BYTES)
                    .setXdbInputStream(inputStream)
                    .asV4();
            this.ip2Region = Ip2Region.create(v4Config, null);
        } catch (IOException | XdbException | InvalidConfigException e) {
            log.error("初始化 ip2region 离线库失败，登录归属地查询已降级", e);
        }
    }

    /**
     * 容器停机时释放 ip2region 实例引用
     */
    @PreDestroy
    public void destroy() {
        Ip2Region current = this.ip2Region;
        this.ip2Region = null;
        if (current == null) {
            return;
        }
        try {
            current.close();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("关闭 ip2region 服务时被中断");
        }
    }

    /**
     * 将客户端 IP 解析为简洁的归属地描述
     * @param rawIp 客户端原始 IP 字符串，可为空
     * @return 内网地址返回"内网IP"，无法识别或未命中返回"XX XX"
     */
    public String resolveLocation(String rawIp) {
        String ip = normalizeIp(rawIp);
        if (ip == null) {
            return UNKNOWN;
        }
        if (isIntranetIp(ip)) {
            return INTRANET;
        }
        Ip2Region current = this.ip2Region;
        if (current == null || ip.indexOf(':') >= 0) {
            return UNKNOWN;
        }
        try {
            String region = current.search(ip);
            return formatRegion(region);
        } catch (InetAddressException | IOException e) {
            return UNKNOWN;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return UNKNOWN;
        }
    }

    /**
     * 规范化原始 IP 字符串并剔除 IPv6 网卡区域后缀
     * @param rawIp 原始 IP 字符串
     * @return 规范化后的 IP；为空或为 unknown 时返回 null
     */
    private String normalizeIp(String rawIp) {
        if (StrUtil.isBlank(rawIp)) {
            return null;
        }
        String ip = rawIp.trim();
        if ("unknown".equalsIgnoreCase(ip)) {
            return null;
        }
        int zoneIndex = ip.indexOf('%');
        if (zoneIndex > 0) {
            ip = ip.substring(0, zoneIndex);
        }
        return ip.isEmpty() ? null : ip;
    }

    /**
     * 仅基于字面量判断是否为内网或回环 IP，避免触发 DNS 解析
     * @param ip 规范化后的 IP 字符串
     * @return true 表示属于内网、回环或未指定地址
     */
    private boolean isIntranetIp(String ip) {
        if (ip.indexOf(':') >= 0) {
            String lower = ip.toLowerCase(Locale.ROOT);
            return "::1".equals(lower)
                    || "0:0:0:0:0:0:0:1".equals(lower)
                    || "::".equals(lower)
                    || lower.startsWith("fe80:")
                    || lower.startsWith("fc")
                    || lower.startsWith("fd");
        }
        if ("0.0.0.0".equals(ip) || "127.0.0.1".equals(ip)) {
            return true;
        }
        try {
            return NetUtil.isInnerIP(ip);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 将 ip2region 管道分隔的原始结果整理为可读地区文本
     * @param rawRegion 原始区域串，格式通常为"国家|省份|城市|运营商"或"国家|区域|省份|城市|运营商"
     * @return 整理后的归属地；缺失有效字段时返回"XX XX"
     */
    static String formatRegion(String rawRegion) {
        if (StrUtil.isBlank(rawRegion)) {
            return UNKNOWN;
        }
        String[] parts = rawRegion.split("\\|");
        if (parts.length == 0) {
            return UNKNOWN;
        }
        for (String part : parts) {
            if (INTRANET.equals(part.trim())) {
                return INTRANET;
            }
        }
        // ip2region v4 数据末段为运营商，剥离末段后保留行政区划字段
        int end = parts.length >= 4 ? parts.length - 1 : parts.length;
        List<String> validParts = new ArrayList<>(end);
        for (int i = 0; i < end; i++) {
            String segment = parts[i].trim();
            if (segment.isEmpty() || "0".equals(segment)) {
                continue;
            }
            if (validParts.isEmpty() || !validParts.get(validParts.size() - 1).equals(segment)) {
                validParts.add(segment);
            }
        }
        if (validParts.isEmpty()) {
            return UNKNOWN;
        }
        // 国内地址已有具体省市时省略"中国"前缀，保持简洁展示
        if ("中国".equals(validParts.get(0)) && validParts.size() > 1) {
            validParts.remove(0);
        }
        return String.join(" ", validParts);
    }
}
