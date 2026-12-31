package com.ymcloud.core.security.utils;

import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.exception.ServiceException;
import com.ymcloud.core.security.domain.LoginUser;
import com.ymcloud.pojo.entity.User;
import com.ymcloud.pojo.enums.RoleType;
import com.ymcloud.pojo.enums.UserStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-26  00:25
 * @Description: 安全服务工具类
 */
public class SecurityUtils {

    /**
     * 获取Authentication
     */
    public static Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * 获取登录用户
     * @return 当前登录用户
     * @throws ServiceException 当前请求未登录
     */
    public static LoginUser getLoginUser() {
        try {
            return (LoginUser) getAuthentication().getPrincipal();
        } catch (Exception e) {
            throw new ServiceException("获取登录用户信息异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取当前用户
     */
    public static User getUser() {
        try {
            return getLoginUser().getUser();
        }catch (Exception e){
            throw new ServiceException("获取当前用户异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取当前用户名
     */
    public static String getUsername() {
        try{
            return getLoginUser().getUsername();
        }catch (Exception e){
            throw new ServiceException("获取当前用户名异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 获取当前用户id
     */
    public static Long getUserId() {
        try{
            return getUser().getId();
        }catch (Exception e){
            throw new ServiceException("获取用户ID异常", HttpStatus.UNAUTHORIZED);
        }
    }

    /**
     * 读取当前已认证用户编号，未登录时直接返回 null 而不抛出异常
     * @return 当前登录用户 ID，匿名请求返回 null
     */
    public static Long getUserIdOrNull() {
        Authentication authentication = getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser
                && loginUser.getUser() != null) {
            return loginUser.getUser().getId();
        }
        return null;
    }

    /**
     * 判断当前登录用户是否为超级管理员或普通管理员
     * @return 是否具有全站题目和比赛管理身份
     */
    public static Boolean isAdmin() {
        RoleType role = getUser().getRole();
        return role == RoleType.ROOT || role == RoleType.ADMIN;
    }

    /**
     * 判断认证用户是否为可用的超级管理员
     * @return 是否为超级管理员
     */
    public static boolean isSuperAdmin() {
        User user = getUser();
        return user != null && user.getRole() == RoleType.ROOT && user.getStatus() == UserStatus.OK;
    }

    /**
     * 生成BCryptPasswordEncoder密码
     *
     * @param password 密码
     * @return 加密字符串
     */
    public static String encryptPassword(String password) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.encode(password);
    }

    /**
     * 判断密码是否相同
     *
     * @param rawPassword 真实密码
     * @param encodedPassword 加密后字符
     * @return 结果
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

}
