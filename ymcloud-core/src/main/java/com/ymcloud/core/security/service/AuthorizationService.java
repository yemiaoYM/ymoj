package com.ymcloud.core.security.service;

import com.ymcloud.core.security.domain.LoginUser;
import com.ymcloud.core.web.mapper.UserMapper;
import com.ymcloud.pojo.entity.User;
import com.ymcloud.pojo.enums.UserStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-10
 * @Description: 用户实时授权服务
 */
@Service
public class AuthorizationService {

    @Autowired
    private UserMapper userMapper;

    /**
     * 刷新当前授权，避免缓存继续保留已经撤销的权限
     * @param loginUser 登录用户
     * @return 账户是否可用
     */
    public boolean refreshAuthorization(LoginUser loginUser) {
        User user = userMapper.selectById(loginUser.getUser().getId());
        if (user == null || user.getStatus() != UserStatus.OK) {
            return false;
        }
        loginUser.setUser(user);
        return true;
    }
}
