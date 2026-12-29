package com.ymcloud.core.security.domain;

import com.alibaba.fastjson2.annotation.JSONField;
import com.ymcloud.pojo.entity.User;
import com.ymcloud.pojo.enums.UserStatus;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * @PackageName: com.ymcloud.core.security.domain
 * @ClassName: LoginUser
 * @Author: Yemiao
 * @CreateTime: 2025-07-18  12:25
 * @Description: 登录认证用户
 */
@Data
public class LoginUser implements UserDetails {

    /**
     * 用户信息缓存在redis中的唯一标识
     */
    private String token;

    /**
     * 登录时间
     */
    private LocalDateTime loginDateTime;

    /**
     * 登录时间
     */
    private Long loginTime;

    /**
     * 过期时间
     */
    private Long expireTime;

    /**
     * IP地址
     */
    private String ipaddr;

    /**
     * 登录地点
     */
    private String loginLocation;

    /**
     * 浏览器类型
     */
    private String browser;

    /**
     * 操作系统
     */
    private String os;

    /**
     * 用户信息
     */
    private User user;

    /**
     * 使用数据库用户创建认证身份
     * @param user 登录用户
     */
    public LoginUser(User user) {
        this.user = user;
    }

    /**
     * 从当前用户角色生成 Spring Security 授权
     * @return 当前身份的角色授权
     */
    @JSONField(serialize = false, deserialize = false)
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getCode()));
    }

    /**
     * 获取密码
     */
    @Override
    public String getPassword() {
        return user.getPassword();
    }

    /**
     * 获取用户名
     */
    @Override
    public String getUsername() {
        return user.getUsername();
    }

    /**
     * 判断账户是否过期
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * 判断账户是否没有锁定
     */
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /**
     * 判断账户凭证（密码）是否未过期
     */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * 判断账户是否可用
     */
    @Override
    public boolean isEnabled() {
        return user.getStatus() == UserStatus.OK;
    }
}
