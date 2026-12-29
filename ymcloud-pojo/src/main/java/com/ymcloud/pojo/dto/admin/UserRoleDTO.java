package com.ymcloud.pojo.dto.admin;

import com.ymcloud.pojo.enums.RoleType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-10
 * @Description: 修改用户的固定角色
 */
@Data
public class UserRoleDTO {

    /**
     * 目标用户的新角色
     */
    @NotNull(message = "请选择用户角色")
    private RoleType role;
}
