package com.ymcloud.core.web.dao.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ymcloud.core.web.dao.ContestEntityService;
import com.ymcloud.core.web.mapper.ContestMapper;
import com.ymcloud.pojo.entity.Contest;
import com.ymcloud.pojo.vo.oj.ContestRankVO;
import org.springframework.stereotype.Service;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-15  23:05
 * @Description: ContestEntityServiceImpl
 */
@Service
public class ContestEntityServiceImpl extends ServiceImpl<ContestMapper, Contest>
        implements ContestEntityService {

    /**
     * 查询指定比赛（ACM 模式）的排行榜数据
     *
     * @param contestId 比赛 ID
     * @return 该比赛的排行榜数据
     */
    @Override
    public Page<ContestRankVO> getAcmContestRank(IPage<ContestRankVO> page, Long contestId, String keyword) {
        return getBaseMapper().getAcmContestRank(page, contestId, keyword);
    }

    /**
     * 查询指定比赛（OI 模式）的排行榜数据
     *
     * @param contestId 比赛 ID
     * @return 该比赛的排行榜数据
     */
    @Override
    public Page<ContestRankVO> getOIContestRank(IPage<ContestRankVO> page, Long contestId, String keyword) {
        return getBaseMapper().getOIContestRank(page, contestId, keyword);
    }

    /**
     * 按当前用户可见范围分页查询公开端比赛列表
     * @param page 分页参数
     * @param keyword 比赛标题检索关键词，可为空
     * @param isAdmin 当前请求是否具备管理员身份
     * @param currentUserId 当前登录用户 ID，匿名访问为 null
     * @param privateVisibility 私有比赛可见性编码
     * @return 符合可见范围的比赛分页数据
     */
    @Override
    public Page<Contest> pagePublicContests(IPage<Contest> page,
                                            String keyword,
                                            boolean isAdmin,
                                            Long currentUserId,
                                            int privateVisibility) {
        return getBaseMapper().pagePublicContests(page, keyword, isAdmin, currentUserId, privateVisibility);
    }
}
