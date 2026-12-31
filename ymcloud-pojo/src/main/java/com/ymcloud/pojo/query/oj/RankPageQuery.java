package com.ymcloud.pojo.query.oj;

import com.ymcloud.pojo.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-12-31
 * @Description: 公开用户排名分页查询条件
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class RankPageQuery extends PageQuery implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 搜索关键字，匹配用户名、昵称或学校
     */
    private String keyword;

    /**
     * 初始化排行榜默认分页大小
     */
    public RankPageQuery() {
        setPageSize(20);
    }
}
