package com.ymcloud.pojo.vo.admin;

import com.ymcloud.pojo.enums.RoleType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 管理端比赛参赛人员列表项
 */
@Data
public class ContestUserTableVO {

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 登录用户名
     */
    private String username;

    /**
     * 用户昵称，未设置时为空
     */
    private String nickname;

    /**
     * 所属学校，未设置时为空
     */
    private String school;

    /**
     * 用户固定角色
     */
    private RoleType role;

    /**
     * 账号状态，1 表示正常，0 表示停用
     */
    private Integer status;

    /**
     * 用户在该比赛中的总提交次数
     */
    private Long submissionCount;

    /**
     * 加入比赛名单的时间
     */
    private LocalDateTime joinedTime;

}
