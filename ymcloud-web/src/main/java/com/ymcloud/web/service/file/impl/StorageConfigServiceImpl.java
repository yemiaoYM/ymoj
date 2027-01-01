package com.ymcloud.web.service.file.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.exception.file.FileException;
import com.ymcloud.core.security.utils.SecurityUtils;
import com.ymcloud.core.storage.config.StorageClientConfig;
import com.ymcloud.core.storage.factory.StorageFactory;
import com.ymcloud.core.web.dao.FileEntityService;
import com.ymcloud.core.web.dao.FileUploadSessionEntityService;
import com.ymcloud.core.web.dao.StorageConfigEntityService;
import com.ymcloud.pojo.dto.admin.StorageConfigDTO;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.entity.FileUploadSession;
import com.ymcloud.pojo.entity.StorageConfig;
import com.ymcloud.pojo.query.admin.StorageConfigPageQuery;
import com.ymcloud.pojo.vo.common.PageVO;
import com.ymcloud.pojo.vo.common.StorageConfigVO;
import com.ymcloud.web.service.file.StorageConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 对象存储配置的分页、维护及默认配置切换
 */
@Service
public class StorageConfigServiceImpl implements StorageConfigService {

    @Autowired
    private StorageConfigEntityService configs;

    @Autowired
    private FileEntityService files;

    @Autowired
    private FileUploadSessionEntityService uploadSessions;

    @Autowired
    private StorageFactory storage;

    /**
     * 分页查询存储配置
     * @param query 分页与配置筛选条件
     * @return 不含凭据的配置分页
     */
    @Override
    public PageVO<StorageConfigVO> queryPageList(StorageConfigPageQuery query) {
        Page<StorageConfig> page = configs.lambdaQuery()
                .eq(StringUtils.hasText(query.getConfigKey()), StorageConfig::getConfigKey, query.getConfigKey())
                .like(StringUtils.hasText(query.getBucketName()), StorageConfig::getBucketName, query.getBucketName())
                .eq(StringUtils.hasText(query.getStatus()), StorageConfig::getStatus, query.getStatus())
                .orderByAsc(StorageConfig::getId)
                .page(Page.of(query.getPageNo(), query.getPageSize()));
        return PageVO.of(page, this::view);
    }

    /**
     * 读取配置详情
     * @param id 配置主键
     * @return 不含凭据的配置详情
     */
    @Override
    public StorageConfigVO queryById(Long id) {
        StorageConfig config = configs.getById(id);
        if (config == null) {
            throw new FileException("存储配置不存在", HttpStatus.NOT_FOUND);
        }
        StorageConfigVO view = view(config);
        view.setReferenced(!referencedKeys(List.of(config)).isEmpty());
        return view;
    }

    /**
     * 新增对象存储配置
     * @param dto 连接参数和凭据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void insert(StorageConfigDTO dto) {
        requireSuperAdmin();
        StorageConfig config = record(dto, null);
        config.setStatus("N");
        config.setCreatedBy(SecurityUtils.getUserId());
        if (!configs.save(config)) {
            throw new FileException("新增存储配置失败");
        }
    }

    /**
     * 按主键更新存储配置，事务提交后刷新对应缓存客户端
     * @param dto 新配置，凭据留空时保留原值
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(StorageConfigDTO dto) {
        requireSuperAdmin();
        if (dto.getId() == null) {
            throw new FileException("存储配置主键不能为空", HttpStatus.BAD_REQUEST);
        }
        StorageConfig old = configs.lambdaQuery()
                .eq(StorageConfig::getId, dto.getId())
                .last("FOR UPDATE")
                .one();
        if (old == null) {
            throw new FileException("存储配置不存在", HttpStatus.NOT_FOUND);
        }
        StorageConfig config = record(dto, old);
        if (!referencedKeys(List.of(old)).isEmpty()
                && !(Objects.equals(old.getConfigKey(), config.getConfigKey())
                && Objects.equals(old.getDriverType(), config.getDriverType())
                && Objects.equals(old.getEndpoint(), config.getEndpoint())
                && Objects.equals(old.getIsHttps(), config.getIsHttps())
                && Objects.equals(old.getPathStyle(), config.getPathStyle())
                && Objects.equals(old.getBucketName(), config.getBucketName()))) {
            throw new FileException("已有文件使用此配置，不能更改配置标识、驱动类型或存储位置", HttpStatus.BAD_REQUEST);
        }
        if (!configs.updateById(config)) {
            throw new FileException("更新存储配置失败");
        }
        evictAfterCommit(List.of(old.getConfigKey(), config.getConfigKey()), false);
    }

    /**
     * 删除未被使用的配置
     * @param ids 配置主键集合
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByIds(List<Long> ids) {
        requireSuperAdmin();
        if (ids.isEmpty()) {
            throw new FileException("请选择存储配置", HttpStatus.BAD_REQUEST);
        }
        List<StorageConfig> selected = configs.lambdaQuery()
                .in(StorageConfig::getId, ids)
                .orderByAsc(StorageConfig::getId)
                .last("FOR UPDATE")
                .list();
        if (selected.size() != Set.copyOf(ids).size()) {
            throw new FileException("存储配置不存在", HttpStatus.NOT_FOUND);
        }
        if (selected.stream().anyMatch(c -> "Y".equals(c.getStatus()))
                || !referencedKeys(selected).isEmpty()) {
            throw new FileException("默认或已有文件引用的配置不能删除", HttpStatus.BAD_REQUEST);
        }
        if (!configs.removeByIds(ids)) {
            throw new FileException("删除存储配置失败");
        }
        evictAfterCommit(selected.stream().map(StorageConfig::getConfigKey).toList(), false);
    }

    /**
     * 切换新上传使用的默认配置并在事务提交后刷新默认配置缓存
     * @param id 配置主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id) {
        requireSuperAdmin();
        if (id == null) {
            throw new FileException("存储配置主键不能为空", HttpStatus.BAD_REQUEST);
        }
        List<StorageConfig> all = configs.lambdaQuery()
                .orderByAsc(StorageConfig::getId)
                .last("FOR UPDATE")
                .list();
        StorageConfig target = all.stream().filter(c -> c.getId().equals(id)).findFirst()
                .orElseThrow(() -> new FileException("存储配置不存在", HttpStatus.NOT_FOUND));
        if (!StringUtils.hasText(target.getAccessKey()) || !StringUtils.hasText(target.getSecretKey())) {
            throw new FileException("请先填写存储访问凭据", HttpStatus.BAD_REQUEST);
        }
        Long operator = SecurityUtils.getUserId();
        configs.lambdaUpdate()
                .eq(StorageConfig::getStatus, "Y")
                .set(StorageConfig::getStatus, "N")
                .set(StorageConfig::getUpdatedBy, operator)
                .update();
        if (!configs.lambdaUpdate()
                .eq(StorageConfig::getId, id)
                .set(StorageConfig::getStatus, "Y")
                .set(StorageConfig::getUpdatedBy, operator)
                .update()) {
            throw new FileException("切换默认存储失败");
        }
        evictAfterCommit(List.of(), true);
    }

    /**
     * 事务提交后刷新或驱逐本机缓存客户端，避免旧连接残留
     * @param keys 需驱逐的配置标识
     * @param evictDefault 是否清除默认配置缓存
     */
    private void evictAfterCommit(List<String> keys, boolean evictDefault) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                keys.stream().distinct().forEach(storage::evict);
                if (evictDefault) {
                    storage.evictDefault();
                }
            }
        });
    }

    /**
     * 校验配置标识唯一性并准备本次保存的凭据和驱动参数
     * @param dto 管理员提交的配置
     * @param old 现有记录，新增时为空
     * @return 待持久化配置
     */
    private StorageConfig record(StorageConfigDTO dto, StorageConfig old) {
        String key = dto.getConfigKey().trim();
        if (configs.lambdaQuery()
                .eq(StorageConfig::getConfigKey, key)
                .ne(old != null, StorageConfig::getId, dto.getId())
                .exists()) {
            throw new FileException("存储配置标识已存在", HttpStatus.CONFLICT);
        }
        StorageConfig config = BeanUtil.copyProperties(dto, StorageConfig.class);
        config.setConfigKey(key);
        config.setDriverType(StringUtils.hasText(dto.getDriverType()) ? dto.getDriverType().trim() : StorageClientConfig.DRIVER_S3);
        config.setPathStyle(!Boolean.FALSE.equals(dto.getPathStyle()));
        config.setId(old == null ? null : old.getId());
        config.setEndpoint(dto.getEndpoint().trim());
        config.setPrefix(Objects.toString(dto.getPrefix(), ""));
        config.setDomain(Objects.toString(dto.getDomain(), ""));
        config.setRemark(Objects.toString(dto.getRemark(), ""));
        config.setRegion(Objects.toString(dto.getRegion(), ""));
        if (old != null && !StringUtils.hasText(dto.getAccessKey()) && !StringUtils.hasText(dto.getSecretKey())) {
            config.setAccessKey(old.getAccessKey());
            config.setSecretKey(old.getSecretKey());
        }
        if (!StringUtils.hasText(config.getAccessKey()) || !StringUtils.hasText(config.getSecretKey())) {
            throw new FileException("请同时填写 Access Key 和 Secret Key", HttpStatus.BAD_REQUEST);
        }
        config.setUpdatedBy(SecurityUtils.getUserId());
        return config;
    }

    /**
     * 批量读取仍有文件记录或上传会话引用的配置标识
     * @param selected 待检查配置集合
     * @return 已被引用的配置标识集合
     */
    private Set<String> referencedKeys(Collection<StorageConfig> selected) {
        if (selected.isEmpty()) {
            return Set.of();
        }
        List<String> keys = selected.stream().map(StorageConfig::getConfigKey).toList();
        Set<String> used = new HashSet<>();
        files.lambdaQuery()
                .select(FileInfo::getService)
                .in(FileInfo::getService, keys)
                .groupBy(FileInfo::getService)
                .list().forEach(item -> used.add(item.getService()));
        uploadSessions.lambdaQuery()
                .select(FileUploadSession::getService)
                .in(FileUploadSession::getService, keys)
                .groupBy(FileUploadSession::getService)
                .list().forEach(item -> used.add(item.getService()));
        return used;
    }

    /**
     * 返回脱敏的存储配置
     * @param config 配置记录
     * @return 脱敏配置视图
     */
    private StorageConfigVO view(StorageConfig config) {
        StorageConfigVO view = BeanUtil.copyProperties(config, StorageConfigVO.class);
        view.setId(config.getId().toString());
        view.setCredentialConfigured(StringUtils.hasText(config.getAccessKey()) && StringUtils.hasText(config.getSecretKey()));
        return view;
    }

    /**
     * 存储凭据维护和默认配置切换仅允许超级管理员执行
     */
    private void requireSuperAdmin() {
        if (!SecurityUtils.isSuperAdmin()) {
            throw new AccessDeniedException("仅超级管理员可以维护存储配置");
        }
    }
}
