package com.ymcloud.pojo.query.admin;

import com.ymcloud.pojo.query.PageQuery;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 管理端比赛参赛人员分页查询参数
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AdminContestUserPageQuery extends PageQuery {

    /**
     * 检索关键词，支持按用户名、昵称或学校模糊匹配
     */
    @Size(max = 50, message = "关键词长度不能超过50")
    private String keyword;

}
