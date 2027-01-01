package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ymcloud.pojo.entity.ContestUser;
import com.ymcloud.pojo.vo.admin.ContestUserTableVO;
import com.ymcloud.pojo.vo.oj.ContestCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @PackageName: com.ymcloud.core.web.mapper
 * @ClassName: ContestUserMapper
 * @Author: Yemiao
 * @CreateTime: 2025-07-25  01:01
 * @Description: ContestUserMapper
 */
@Mapper
public interface ContestUserMapper extends BaseMapper<ContestUser> {

    /**
     * 根据比赛id列表查询每个比赛的参与人数
     * @param contestIds 比赛id列表
     * @return 每个比赛的参与人数
     */
    List<ContestCountVO> getCountByContestIds(@Param("contestIds") List<Long> contestIds);

    /**
     * 分页查询指定比赛的参赛人员列表，汇总每人当前比赛提交数
     * @param page 分页参数
     * @param contestId 比赛 ID
     * @param keyword 按用户名、昵称或学校匹配的关键词，可为空
     * @return 参赛人员分页数据
     */
    Page<ContestUserTableVO> pageContestUsers(IPage<ContestUserTableVO> page,
                                              @Param("contestId") Long contestId,
                                              @Param("keyword") String keyword);

}
