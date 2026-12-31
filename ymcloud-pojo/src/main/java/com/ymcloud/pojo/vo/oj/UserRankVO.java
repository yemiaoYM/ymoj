package com.ymcloud.pojo.vo.oj;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 公开用户排行榜展示对象
 */
@Data
public class UserRankVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 全局排名，从 1 开始
     */
    private Long rank;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户昵称
     */
    private String nickname;

    /**
     * 用户头像
     */
    private String avatar;

    /**
     * 所属学校
     */
    private String school;

    /**
     * 已通过的不同题目数量
     */
    private Long acCount;

    /**
     * 总提交次数
     */
    private Long totalCount;
}
