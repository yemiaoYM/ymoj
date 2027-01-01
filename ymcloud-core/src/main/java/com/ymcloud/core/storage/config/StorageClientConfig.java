package com.ymcloud.core.storage.config;

import com.ymcloud.core.storage.exception.S3StorageException;
import com.ymcloud.core.storage.util.BucketUrlUtil;
import com.ymcloud.pojo.entity.StorageConfig;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.springframework.util.StringUtils;

import java.net.URI;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-18
 * @Description: 用于创建和比对存储客户端的不可变连接参数
 */
@Getter
@EqualsAndHashCode
@ToString(of = {"configKey", "driverType", "endpoint", "bucket", "prefix", "region", "pathStyle"})
public final class StorageClientConfig {

    /**
     * S3 兼容协议驱动标识
     */
    public static final String DRIVER_S3 = "S3";

    /**
     * 存储配置标识
     */
    private final String configKey;

    /**
     * 显式声明的协议驱动类型
     */
    private final String driverType;

    /**
     * 对象存储服务端点地址
     */
    private final URI endpoint;

    /**
     * 是否启用路径式访问
     */
    private final boolean pathStyle;

    /**
     * 目标存储桶名称
     */
    private final String bucket;

    /**
     * 规范化后的对象键前缀，无前缀时为空串
     */
    private final String prefix;

    /**
     * 签名所用区域标识
     */
    private final String region;

    /**
     * 访问标识
     */
    private final String accessKey;

    /**
     * 访问密钥
     */
    private final String secretKey;

    private StorageClientConfig(String configKey, String driverType, URI endpoint, boolean pathStyle,
                                String bucket, String prefix, String region, String accessKey, String secretKey) {
        this.configKey = configKey;
        this.driverType = driverType;
        this.endpoint = endpoint;
        this.pathStyle = pathStyle;
        this.bucket = bucket;
        this.prefix = prefix;
        this.region = region;
        this.accessKey = accessKey;
        this.secretKey = secretKey;
    }

    /**
     * 从持久化存储配置构造客户端参数，严格使用显式驱动类型与路径式访问开关
     * @param row 持久化存储配置
     * @return 不可变客户端参数
     */
    public static StorageClientConfig fromEntity(StorageConfig row) {
        if (!StringUtils.hasText(row.getEndpoint())) {
            throw new S3StorageException("存储端点未配置");
        }
        if (!StringUtils.hasText(row.getBucketName())) {
            throw new S3StorageException("存储桶未配置");
        }
        if (!StringUtils.hasText(row.getAccessKey()) || !StringUtils.hasText(row.getSecretKey())) {
            throw new S3StorageException("存储访问凭据未配置");
        }
        String driver = StringUtils.hasText(row.getDriverType()) ? row.getDriverType().trim() : DRIVER_S3;
        if (!DRIVER_S3.equals(driver)) {
            throw new S3StorageException("不支持的存储驱动类型：" + driver);
        }
        boolean https = "Y".equals(row.getIsHttps());
        boolean pathStyle = !Boolean.FALSE.equals(row.getPathStyle());
        String region = StringUtils.hasText(row.getRegion()) ? row.getRegion().trim() : "us-east-1";
        String prefix = normalizePrefix(row.getPrefix());
        return new StorageClientConfig(
                row.getConfigKey().trim(),
                driver,
                BucketUrlUtil.endpoint(https, row.getEndpoint()),
                pathStyle,
                row.getBucketName().trim(),
                prefix,
                region,
                row.getAccessKey(),
                row.getSecretKey()
        );
    }

    /**
     * 规范化对象键前缀，去除首尾斜杠
     * @param raw 原始前缀配置
     * @return 规范化前缀，空时返回空串
     */
    private static String normalizePrefix(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        return raw.trim().replaceAll("^/+|/+$", "");
    }
}
