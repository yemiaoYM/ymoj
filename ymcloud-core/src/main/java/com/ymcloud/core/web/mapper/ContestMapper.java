package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ymcloud.pojo.entity.Contest;
import com.ymcloud.pojo.vo.oj.ContestRankVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @PackageName: com.ymcloud.core.web.mapper
 * @ClassName: ContestMapper
 * @Author: Yemiao
 * @CreateTime: 2025-07-22  19:43
 * @Description: ContestMapper
 */
@Mapper
public interface ContestMapper extends BaseMapper<Contest> {

    /**
     * 查询指定比赛（ACM 模式）的排行榜数据
     *
     * @param contestId 比赛 ID
     * @return 该比赛的排行榜数据
     */
    Page<ContestRankVO> getAcmContestRank(IPage<ContestRankVO> page,
                                          @Param("contestId") Long contestId,
                                          @Param("keyword") String keyword);

    /**
     * 查询指定比赛（OI 模式）的排行榜数据
     *
     * @param contestId 比赛 ID
     * @return 该比赛的排行榜数据
     */
    Page<ContestRankVO> getOIContestRank(IPage<ContestRankVO> page,
                                         @Param("contestId") Long contestId,
                                         @Param("keyword") String keyword);

    /**
     * 按当前用户可见范围分页查询公开端比赛列表
     * 管理员可见全部比赛，普通登录用户额外可见本人创建或已加入名单的私有比赛
     * @param page 分页参数
     * @param keyword 比赛标题检索关键词，可为空
     * @param isAdmin 当前请求是否具备管理员身份
     * @param currentUserId 当前登录用户 ID，匿名访问为 null
     * @param privateVisibility 私有比赛可见性编码
     * @return 符合可见范围的比赛分页数据
     */
    Page<Contest> pagePublicContests(IPage<Contest> page,
                                     @Param("keyword") String keyword,
                                     @Param("isAdmin") boolean isAdmin,
                                     @Param("currentUserId") Long currentUserId,
                                     @Param("privateVisibility") int privateVisibility);
}
