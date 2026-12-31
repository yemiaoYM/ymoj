package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ymcloud.pojo.entity.UserAcproblem;
import com.ymcloud.pojo.vo.oj.UserAcRankVO;
import com.ymcloud.pojo.vo.oj.UserRankVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @PackageName: com.ymcloud.core.web.mapper
 * @ClassName: UserAcproblemMapper
 * @Author: Yemiao
 * @CreateTime: 2025-07-31  15:24
 * @Description: UserAcproblemMapper
 */
@Mapper
public interface UserAcproblemMapper extends BaseMapper<UserAcproblem> {

    /**
     * 用户ac数量排名
     * @return 用户ac数量排名列表
     */
    List<UserAcRankVO> selectUserAcRank();

    /**
     * 统计符合条件的启用用户数量，用于排行榜分页
     * @param keyword 可选关键字，匹配用户名、昵称或学校
     * @return 符合条件的用户总数
     */
    long countUserRanks(@Param("keyword") String keyword);

    /**
     * 按全局排名分页查询启用用户的通过题数与提交统计
     * @param keyword 可选关键字，在全局排名计算后过滤用户名、昵称或学校
     * @param offset 分页偏移量
     * @param limit 单页条数
     * @return 当前页用户排名列表
     */
    List<UserRankVO> selectUserRanks(@Param("keyword") String keyword,
                                     @Param("offset") long offset,
                                     @Param("limit") int limit);

}
