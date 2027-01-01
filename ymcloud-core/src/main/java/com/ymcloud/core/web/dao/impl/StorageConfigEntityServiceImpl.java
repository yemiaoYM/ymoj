package com.ymcloud.core.web.dao.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ymcloud.core.web.dao.StorageConfigEntityService;
import com.ymcloud.core.web.mapper.StorageConfigMapper;
import com.ymcloud.pojo.entity.StorageConfig;
import org.springframework.stereotype.Service;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 存储配置实体访问实现
 */
@Service
public class StorageConfigEntityServiceImpl extends ServiceImpl<StorageConfigMapper, StorageConfig>
        implements StorageConfigEntityService {

    /**
     * 读取当前默认启用的存储配置
     * @return 默认存储配置，未设置时为空
     */
    @Override
    public StorageConfig getDefaultConfig() {
        return lambdaQuery()
                .eq(StorageConfig::getStatus, "Y")
                .one();
    }

    /**
     * 根据配置标识查找已有文件的存储位置
     * @param key 存储配置标识
     * @return 配置记录，已删除时为空
     */
    @Override
    public StorageConfig getByConfigKey(String key) {
        return lambdaQuery()
                .eq(StorageConfig::getConfigKey, key)
                .one();
    }
}
