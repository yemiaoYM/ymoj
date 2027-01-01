package com.ymcloud.core.web.dao;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ymcloud.pojo.entity.Contest;
import com.ymcloud.pojo.vo.oj.ContestRankVO;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-15  23:05
 * @Description: ContestEntityService
 */
public interface ContestEntityService extends IService<Contest> {

    /**
     * 查询指定比赛（ACM 模式）的排行榜数据
     *
     * @param contestId 比赛 ID
     * @return 该比赛的排行榜数据
     */
    Page<ContestRankVO> getAcmContestRank(IPage<ContestRankVO> page, Long contestId, String keyword);

    /**
     * 查询指定比赛（OI 模式）的排行榜数据
     *
     * @param contestId 比赛 ID
     * @return 该比赛的排行榜数据
     */
    Page<ContestRankVO> getOIContestRank(IPage<ContestRankVO> page, Long contestId, String keyword);

    /**
     * 按当前用户可见范围分页查询公开端比赛列表
     * @param page 分页参数
     * @param keyword 比赛标题检索关键词，可为空
     * @param isAdmin 当前请求是否具备管理员身份
     * @param currentUserId 当前登录用户 ID，匿名访问为 null
     * @param privateVisibility 私有比赛可见性编码
     * @return 符合可见范围的比赛分页数据
     */
    Page<Contest> pagePublicContests(IPage<Contest> page,
                                     String keyword,
                                     boolean isAdmin,
                                     Long currentUserId,
                                     int privateVisibility);
}
