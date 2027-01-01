package com.ymcloud.core.storage.factory;

import com.ymcloud.core.storage.client.S3StorageClient;
import com.ymcloud.core.storage.client.StorageClient;
import com.ymcloud.core.storage.config.StorageClientConfig;
import com.ymcloud.core.storage.exception.S3StorageException;
import com.ymcloud.core.storage.model.UploadedPart;
import com.ymcloud.core.web.dao.StorageConfigEntityService;
import com.ymcloud.pojo.entity.StorageConfig;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 缓存对象存储客户端并通过引用计数延迟释放旧连接，防止配置热更新掐断在途流
 */
@Component
public class StorageFactory {

    private static final long CONFIG_REFRESH_NANOS = TimeUnit.SECONDS.toNanos(60);

    @Autowired
    private StorageConfigEntityService configs;

    private final Map<String, ManagedClient> clients = new ConcurrentHashMap<>();
    private final ReentrantReadWriteLock lifecycle = new ReentrantReadWriteLock();
    private volatile DefaultCache defaultCache;
    private boolean closed;

    /**
     * 获取当前默认配置的客户端
     * @return 受工厂生命周期管理的共享客户端
     */
    public StorageClient instance() {
        String key = resolveDefaultConfigKey();
        return instance(key);
    }

    /**
     * 按配置标识获取客户端，优先复用缓存并在配置变更时安全切换
     * @param configKey 存储配置标识
     * @return 受工厂生命周期管理的共享客户端
     */
    public StorageClient instance(String configKey) {
        if (!StringUtils.hasText(configKey)) {
            throw new S3StorageException("存储配置标识不能为空");
        }
        long now = System.nanoTime();
        ManagedClient cached = clients.get(configKey);
        if (cached != null && !cached.isRetired() && now - cached.verifiedAtNanos < CONFIG_REFRESH_NANOS) {
            return cached;
        }
        StorageConfig row = configs.getByConfigKey(configKey);
        if (row == null) {
            evict(configKey);
            throw new S3StorageException("存储配置不存在");
        }
        StorageClientConfig targetConfig = StorageClientConfig.fromEntity(row);
        var lock = lifecycle.readLock();
        lock.lock();
        try {
            if (closed) {
                throw new S3StorageException("存储工厂已关闭");
            }
            ManagedClient[] retired = new ManagedClient[1];
            ManagedClient active = clients.compute(configKey, (key, previous) -> {
                if (previous != null && !previous.isRetired() && previous.delegate.config().equals(targetConfig)) {
                    previous.verifiedAtNanos = now;
                    return previous;
                }
                if (previous != null) {
                    retired[0] = previous;
                }
                return new ManagedClient(new S3StorageClient(targetConfig), now);
            });
            if (retired[0] != null) {
                retired[0].retire();
            }
            return active;
        } finally {
            lock.unlock();
        }
    }

    /**
     * 驱逐指定配置标识的缓存客户端并延迟回收连接，确保在途传输不受影响
     * @param configKey 已变更或删除的配置标识
     */
    public void evict(String configKey) {
        if (!StringUtils.hasText(configKey)) {
            return;
        }
        var lock = lifecycle.readLock();
        lock.lock();
        try {
            ManagedClient removed = clients.remove(configKey);
            if (removed != null) {
                removed.retire();
            }
            DefaultCache currentDefault = defaultCache;
            if (currentDefault != null && configKey.equals(currentDefault.configKey)) {
                defaultCache = null;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * 清除默认配置缓存，下次默认上传立即使用新默认配置
     */
    public void evictDefault() {
        defaultCache = null;
    }

    /**
     * 解析当前默认配置标识，减少高频读写对数据库的重复查询
     * @return 默认存储配置标识
     */
    private String resolveDefaultConfigKey() {
        long now = System.nanoTime();
        DefaultCache cached = defaultCache;
        if (cached != null && now - cached.loadedAtNanos < CONFIG_REFRESH_NANOS) {
            return cached.configKey;
        }
        StorageConfig row = configs.getDefaultConfig();
        if (row == null) {
            defaultCache = null;
            throw new S3StorageException("未设置默认存储配置");
        }
        defaultCache = new DefaultCache(row.getConfigKey(), now);
        return row.getConfigKey();
    }

    /**
     * 应用停止时标记所有缓存客户端退出并关闭空闲连接
     */
    @PreDestroy
    public void close() {
        var lock = lifecycle.writeLock();
        lock.lock();
        try {
            closed = true;
            defaultCache = null;
            clients.values().forEach(ManagedClient::retire);
            clients.clear();
        } finally {
            lock.unlock();
        }
    }

    /**
     * 默认配置标识快照
     */
    private static final class DefaultCache {

        private final String configKey;
        private final long loadedAtNanos;

        private DefaultCache(String configKey, long loadedAtNanos) {
            this.configKey = configKey;
            this.loadedAtNanos = loadedAtNanos;
        }
    }

    /**
     * 带在途引用计数的托管客户端，最后一个请求或流关闭后再真正关闭底层连接池
     */
    private static final class ManagedClient implements StorageClient {

        private final S3StorageClient delegate;
        private int inFlight;
        private boolean retired;
        private boolean closed;
        private volatile long verifiedAtNanos;

        private ManagedClient(S3StorageClient delegate, long verifiedAtNanos) {
            this.delegate = delegate;
            this.verifiedAtNanos = verifiedAtNanos;
        }

        private synchronized boolean isRetired() {
            return retired;
        }

        private synchronized void acquire() {
            if (retired) {
                throw new S3StorageException("存储配置已更新，请重试当前操作");
            }
            inFlight++;
        }

        private void release() {
            boolean shouldClose;
            synchronized (this) {
                inFlight--;
                shouldClose = retired && inFlight == 0 && !closed;
                if (shouldClose) {
                    closed = true;
                }
            }
            if (shouldClose) {
                delegate.close();
            }
        }

        private void retire() {
            boolean shouldClose;
            synchronized (this) {
                retired = true;
                shouldClose = inFlight == 0 && !closed;
                if (shouldClose) {
                    closed = true;
                }
            }
            if (shouldClose) {
                delegate.close();
            }
        }

        @Override
        public String configKey() {
            return delegate.configKey();
        }

        @Override
        public String buildObjectKey(Long objectId) {
            return delegate.buildObjectKey(objectId);
        }

        @Override
        public void putObject(String objectKey, InputStream input, long contentLength, String contentType) {
            acquire();
            try {
                delegate.putObject(objectKey, input, contentLength, contentType);
            } finally {
                release();
            }
        }

        @Override
        public InputStream openObject(String objectKey) {
            acquire();
            try {
                InputStream stream = delegate.openObject(objectKey);
                return new ReleasingInputStream(stream, this);
            } catch (RuntimeException e) {
                release();
                throw e;
            }
        }

        @Override
        public void deleteObject(String objectKey) {
            acquire();
            try {
                delegate.deleteObject(objectKey);
            } finally {
                release();
            }
        }

        @Override
        public String createMultipartUpload(String objectKey, String contentType) {
            acquire();
            try {
                return delegate.createMultipartUpload(objectKey, contentType);
            } finally {
                release();
            }
        }

        @Override
        public String uploadPart(String objectKey, String uploadId, int partNumber, InputStream input, long partSize) {
            acquire();
            try {
                return delegate.uploadPart(objectKey, uploadId, partNumber, input, partSize);
            } finally {
                release();
            }
        }

        @Override
        public List<UploadedPart> listParts(String objectKey, String uploadId) {
            acquire();
            try {
                return delegate.listParts(objectKey, uploadId);
            } finally {
                release();
            }
        }

        @Override
        public void completeMultipartUpload(String objectKey, String uploadId, List<UploadedPart> parts) {
            acquire();
            try {
                delegate.completeMultipartUpload(objectKey, uploadId, parts);
            } finally {
                release();
            }
        }

        @Override
        public void abortMultipartUpload(String objectKey, String uploadId) {
            acquire();
            try {
                delegate.abortMultipartUpload(objectKey, uploadId);
            } finally {
                release();
            }
        }

        @Override
        public void close() {
            retire();
        }
    }

    /**
     * 在读取流关闭时精确释放一次托管客户端引用
     */
    private static final class ReleasingInputStream extends FilterInputStream {

        private final ManagedClient owner;
        private final AtomicBoolean released = new AtomicBoolean(false);

        private ReleasingInputStream(InputStream in, ManagedClient owner) {
            super(in);
            this.owner = owner;
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
            } finally {
                if (released.compareAndSet(false, true)) {
                    owner.release();
                }
            }
        }
    }
}
