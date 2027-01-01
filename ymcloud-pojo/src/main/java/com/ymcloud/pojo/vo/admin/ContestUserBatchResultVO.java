package com.ymcloud.pojo.vo.admin;

import lombok.Data;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 批量添加比赛参赛人员结果
 */
@Data
public class ContestUserBatchResultVO {

    /**
     * 本次实际新增的参赛人数
     */
    private Integer addedCount;

    /**
     * 已在参赛名单中而跳过的用户名列表
     */
    private List<String> existingUsernames;

    /**
     * 未查找到对应账号的用户名列表
     */
    private List<String> notFoundUsernames;

}
