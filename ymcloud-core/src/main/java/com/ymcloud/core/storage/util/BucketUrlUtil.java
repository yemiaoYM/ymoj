package com.ymcloud.core.storage.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.net.URI;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-18
 * @Description: 为对象存储端点生成标准协议地址
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BucketUrlUtil {

    /**
     * 使用配置的协议生成端点地址
     * @param useHttps 是否使用 HTTPS
     * @param address 主机和可选端口，可以带协议头
     * @return SDK 端点地址
     */
    public static URI endpoint(boolean useHttps, String address) {
        String host = address.trim().replaceFirst("(?i)^https?://", "").replaceFirst("/+$", "");
        return URI.create((useHttps ? "https://" : "http://") + host);
    }
}
