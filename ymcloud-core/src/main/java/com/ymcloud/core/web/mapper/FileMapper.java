package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.pojo.query.admin.AdminFilePageQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-02
 * @Description: 逻辑文件元数据持久层映射
 */
@Mapper
public interface FileMapper extends BaseMapper<FileInfo> {

    /**
     * 分页查询后台可管理文件，排除隐藏测试数据与失效业务附件
     * @param page 分页参数
     * @param query 文件筛选条件
     * @return 文件分页结果
     */
    Page<FileInfo> pageAuthorized(@Param("page") Page<FileInfo> page,
                                  @Param("query") AdminFilePageQuery query);

    /**
     * 将当前用户预上传的正文图片关联到新建业务记录
     * @param fileIds 本次提交的图片主键
     * @param type 创建入口确定的文件业务类型
     * @param bizId 新建业务的数据库主键
     * @param userId 当前登录用户主键
     * @return 实际绑定的行数
     */
    int bindImages(@Param("fileIds") List<Long> fileIds, @Param("type") FileBizType type,
                   @Param("bizId") Long bizId, @Param("userId") Long userId);
}
