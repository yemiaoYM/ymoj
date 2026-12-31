package com.ymcloud.core.web.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ymcloud.pojo.entity.UserAcproblem;
import com.ymcloud.pojo.query.oj.RankPageQuery;
import com.ymcloud.pojo.vo.oj.UserAcRankVO;
import com.ymcloud.pojo.vo.oj.UserRankVO;

import java.util.List;

/**
 * @PackageName: com.ymcloud.core.web.dao
 * @ClassName: UserAcproblemEntityService
 * @Author: Yemiao
 * @CreateTime: 2025-07-31  15:24
 * @Description: UserAcproblemEntityService
 */
public interface UserAcproblemEntityService extends IService<UserAcproblem> {

    /**
     * 聚合用户已 AC 题目数并排序。
     * @return 用户 AC 排名列表
     */
    List<UserAcRankVO> listUserAcRank();

    /**
     * 分页查询全站启用用户的通过题数与提交排行榜
     * @param query 排名分页与搜索参数
     * @return 排行榜分页结果
     */
    Page<UserRankVO> pageUserRanks(RankPageQuery query);
}
