package com.ymcloud.core.web.dao;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ymcloud.pojo.entity.StorageConfig;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 存储配置实体访问契约
 */
public interface StorageConfigEntityService extends IService<StorageConfig> {

    /**
     * 读取当前默认启用的存储配置
     * @return 默认存储配置，未设置时为空
     */
    StorageConfig getDefaultConfig();

    /**
     * 根据配置标识读取存储配置
     * @param key 存储配置标识
     * @return 配置记录，已删除时为空
     */
    StorageConfig getByConfigKey(String key);
}
