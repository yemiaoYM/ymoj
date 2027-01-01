package com.ymcloud.core.web.dao.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ymcloud.core.web.dao.FileUploadSessionEntityService;
import com.ymcloud.core.web.mapper.FileUploadSessionMapper;
import com.ymcloud.pojo.entity.FileUploadSession;
import org.springframework.stereotype.Service;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 分片上传会话实体访问实现
 */
@Service
public class FileUploadSessionEntityServiceImpl extends ServiceImpl<FileUploadSessionMapper, FileUploadSession>
        implements FileUploadSessionEntityService {
}
