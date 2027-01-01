package com.ymcloud.web.service.common.impl;

import com.alibaba.fastjson2.JSON;
import com.ymcloud.common.constant.FileConstants;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.constant.SystemSettingConstants;
import com.ymcloud.common.exception.file.FileException;
import com.ymcloud.core.web.dao.FileEntityService;
import com.ymcloud.core.web.dao.SystemSettingEntityService;
import com.ymcloud.pojo.dto.admin.CarouselSettingDTO;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.entity.SystemSetting;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.web.service.common.CarouselSettingService;
import com.ymcloud.web.service.file.ImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-24
 * @Description: 校验轮播图片并保存有序文件引用，复用系统配置和统一存储
 */
@Service
public class CarouselSettingServiceImpl implements CarouselSettingService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/png", "image/jpeg", "image/webp", "image/gif"
    );

    @Autowired
    private SystemSettingEntityService settings;

    @Autowired
    private ImageService imageService;

    @Autowired
    private FileEntityService files;

    /**
     * 获取轮播图图片列表
     * @return 图片地址列表
     */
    @Override
    public List<String> list() {
        SystemSetting setting = settings.lambdaQuery()
                .eq(SystemSetting::getSettingKey, SystemSettingConstants.HOME_CAROUSEL)
                .one();
        if (setting == null || setting.getSettingValue() == null) {
            return List.of();
        }
        List<String> parsed = JSON.parseArray(setting.getSettingValue(), String.class);
        return parsed == null ? List.of() : parsed;
    }

    /**
     * 上传轮播图并返回追加后的预览列表
     * @param file 轮播图片
     * @return 更新后的轮播图地址列表
     */
    @Override
    public List<String> uploadCarousel(MultipartFile file) {
        Long fileId = imageService.upload(file);
        List<String> list = new ArrayList<>(list());
        list.add(FileConstants.PUBLIC_URL_PREFIX + fileId);
        return list;
    }

    /**
     * 校验全部地址为站内公开图片后保存轮播顺序
     * @param dto 轮播图片地址列表，空数组表示关闭轮播
     */
    @Override
    public void save(CarouselSettingDTO dto) {
        List<String> urls = dto.getImgApiUrl();
        validateCarouselUrls(urls);
        String value = JSON.toJSONString(urls);
        boolean updated = settings.lambdaUpdate()
                .eq(SystemSetting::getSettingKey, SystemSettingConstants.HOME_CAROUSEL)
                .set(SystemSetting::getSettingValue, value)
                .update();
        if (!updated) {
            SystemSetting setting = new SystemSetting();
            setting.setSettingKey(SystemSettingConstants.HOME_CAROUSEL);
            setting.setSettingValue(value);
            if (!settings.save(setting)) {
                throw new FileException("保存轮播图配置失败");
            }
        }
    }

    /**
     * 校验轮播图地址均指向站内公开通用图片，防止注入外链或越权引用私有文件
     * @param urls 待保存的地址列表
     */
    private void validateCarouselUrls(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        List<Long> fileIds = new ArrayList<>(urls.size());
        for (String url : urls) {
            if (url == null || !url.startsWith(FileConstants.PUBLIC_URL_PREFIX)) {
                throw new FileException("轮播图地址必须为本站公开图片地址", HttpStatus.BAD_REQUEST);
            }
            try {
                fileIds.add(Long.valueOf(url.substring(FileConstants.PUBLIC_URL_PREFIX.length())));
            } catch (NumberFormatException e) {
                throw new FileException("轮播图文件编号无效", HttpStatus.BAD_REQUEST, e);
            }
        }
        List<Long> distinctIds = fileIds.stream().distinct().toList();
        Map<Long, FileInfo> fileMap = files.listByIds(distinctIds).stream()
                .collect(Collectors.toMap(FileInfo::getId, file -> file));
        for (Long id : distinctIds) {
            FileInfo file = fileMap.get(id);
            if (file == null || file.getBizType() != FileBizType.GENERAL
                    || !ALLOWED_IMAGE_TYPES.contains(String.valueOf(file.getFileType()))) {
                throw new FileException("轮播图不存在或不是公开图片，请重新上传", HttpStatus.BAD_REQUEST);
            }
        }
    }
}
