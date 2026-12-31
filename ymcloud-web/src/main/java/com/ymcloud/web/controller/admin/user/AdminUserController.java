package com.ymcloud.web.controller.admin.user;

import com.ymcloud.common.result.Result;
import com.ymcloud.core.annotation.RepeatSubmit;
import com.ymcloud.pojo.dto.admin.ResetUserPasswordDTO;
import com.ymcloud.pojo.dto.admin.UpdateUserStatusDTO;
import com.ymcloud.pojo.dto.admin.UserDTO;
import com.ymcloud.pojo.dto.admin.UserRoleDTO;
import com.ymcloud.pojo.entity.User;
import com.ymcloud.pojo.query.admin.AdminUserPageQuery;
import com.ymcloud.pojo.vo.common.PageVO;
import com.ymcloud.web.service.admin.AdminUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @PackageName: com.ymcloud.web.controller.admin.user
 * @ClassName: AdminUserController
 * @Author: Yemiao
 * @CreateTime: 2025-09-13  19:27
 * @Description: 管理用户控制器
 */
@RestController
@RequestMapping("/admin/user")
public class AdminUserController {

    @Autowired
    private AdminUserService adminUserService;

    /**
     * 分配用户角色
     * @param id 用户ID
     * @param dto 角色分配信息
     * @return 操作结果
     */
    @PreAuthorize("hasRole('ROOT')")
    @PutMapping("/{id}/role")
    public Result<Void> updateUserRole(@PathVariable("id") Long id, @Validated @RequestBody UserRoleDTO dto) {
        adminUserService.updateUserRole(id, dto.getRole());
        return Result.ok();
    }

    /**
     * 查询用户列表
     * @param pageQuery 查询条件
     * @return 用户列表
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @GetMapping("/list")
    public Result<PageVO<User>> queryList(@Validated AdminUserPageQuery pageQuery) {
        PageVO<User> page = adminUserService.queryList(pageQuery);
        return Result.ok(page);
    }

    /**
     * 根据ID查询用户
     * @param id 用户ID
     * @return 用户信息
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @GetMapping("/{id}")
    public Result<User> getUserById(@PathVariable("id") Long id) {
        User user = adminUserService.getUserById(id);
        return Result.ok(user);
    }

    /**
     * 新增用户
     * @param user 用户信息
     * @return 操作结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交新增用户请求")
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PostMapping
    public Result<Void> addUser(@RequestBody @Validated UserDTO user) {
        adminUserService.addUser(user);
        return Result.ok();
    }

    /**
     * 修改用户
     * @param user 用户信息
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PutMapping
    public Result<Void> updateUser(@Validated @RequestBody UserDTO user) {
        adminUserService.updateUser(user);
        return Result.ok();
    }

    /**
     * 根据ID删除用户
     * @param ids 用户ID
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @DeleteMapping("/{ids}")
    public Result<?> deleteUserById(@PathVariable("ids") List<Long> ids) {
        adminUserService.deleteUserById(ids);
        return Result.ok().msg("删除成功");
    }

    /**
     * 修改用户状态
     * @param dto 请求体
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PutMapping("/status")
    public Result<Void> updateUserStatus(@Validated @RequestBody UpdateUserStatusDTO dto) {
        adminUserService.updateUserStatus(dto);
        return Result.ok();
    }

    /**
     * 重置用户密码
     * @param dto 请求体
     * @return 操作结果
     */
    @PreAuthorize("hasAnyRole('ROOT', 'ADMIN')")
    @PutMapping("/reset-password")
    public Result<Void> resetPassword(@Validated @RequestBody ResetUserPasswordDTO dto) {
        adminUserService.resetPassword(dto);
        return Result.ok();
    }

}
