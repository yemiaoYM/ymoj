package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ymcloud.pojo.entity.FileUploadSession;
import org.apache.ibatis.annotations.Mapper;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 分片上传会话持久层映射
 */
@Mapper
public interface FileUploadSessionMapper extends BaseMapper<FileUploadSession> {
}
