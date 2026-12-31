package com.ymcloud.web.controller.common;

import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RateLimit;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.core.enums.LimitScope;
import com.ymcloud.pojo.dto.ForgetPasswordDTO;
import com.ymcloud.pojo.dto.LoginDTO;
import com.ymcloud.pojo.dto.RegisterDTO;
import com.ymcloud.pojo.dto.ResetPasswordDTO;
import com.ymcloud.web.service.oj.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @PackageName: com.ymcloud.web.controller.user
 * @ClassName: LoginController
 * @Author: Yemiao
 * @CreateTime: 2025-07-18  22:45
 * @Description: 登录注册控制器
 */
@Slf4j
@RestController
public class LoginController {

    @Autowired
    private UserService userService;

    /**
     * 用户登录
     * @param loginDTO 登录请求体
     * @return token
     */
    @RateLimit(key = "auth:login", window = 60, max = 30, scope = LimitScope.IP, message = "登录请求过于频繁，请稍后再试")
    @PostMapping("/login")
    public Result<String> login(@Validated @RequestBody LoginDTO loginDTO) {
        log.info("用户登录：{}",loginDTO.getUsername());
        String token=userService.login(loginDTO);
        return Result.ok(token).msg("登录成功");
    }

    /**
     * 用户注册
     * @param registerDTO 注册请求体
     */
    @RateLimit(key = "auth:register", window = 600, max = 5, scope = LimitScope.IP, message = "注册请求过于频繁，请稍后再试")
    @RepeatSubmit(interval = 5000, message = "请勿重复提交注册请求")
    @PostMapping("/register")
    public Result<?> register(@Validated @RequestBody RegisterDTO registerDTO) {
        userService.register(registerDTO);
        return Result.ok().msg("注册成功");
    }

    /**
     * 获取忘记密码用户的邮箱验证码
     * @param forgetPasswordDTO 请求体
     * @return 验证码的唯一标识
     */
    @RateLimit(key = "auth:forget-code:min", window = 60, max = 5, scope = LimitScope.IP, failClosed = true, message = "发送验证码过于频繁，请稍后再试")
    @RateLimit(key = "auth:forget-code:hour", window = 3600, max = 20, scope = LimitScope.IP, failClosed = true, message = "当前小时发送次数已达上限，请稍后再试")
    @RepeatSubmit(interval = 3000, message = "验证码正在发送，请勿重复操作")
    @PostMapping("/forget-code")
    public Result<String> getForgetCode(@Validated @RequestBody ForgetPasswordDTO forgetPasswordDTO) {
        log.info("用户：{}，电子邮箱为：{}，忘记密码",forgetPasswordDTO.getUsername(),forgetPasswordDTO.getEmail());
        String uuid=userService.getForgetCode(forgetPasswordDTO);
        return Result.ok(uuid).msg("发送成功，有效期为5分钟，请及时验证");
    }

    /**
     * 通过忘记密码来重置密码
     * @param resetPasswordDTO 请求体
     */
    @RateLimit(key = "auth:forget-password", window = 60, max = 15, scope = LimitScope.IP, message = "重置密码请求过于频繁，请稍后再试")
    @PutMapping("/forget-password")
    public Result<?> forgetPassword(@Validated @RequestBody ResetPasswordDTO resetPasswordDTO) {
        log.info("用户：{}通过忘记密码来重置密码",resetPasswordDTO.getUsername());
        userService.forgetPassword(resetPasswordDTO);
        return Result.ok().msg("重置密码成功请返回进行登录");
    }

}
