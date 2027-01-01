package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ymcloud.pojo.entity.StorageConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 存储配置持久层映射
 */
@Mapper
public interface StorageConfigMapper extends BaseMapper<StorageConfig> {
}
