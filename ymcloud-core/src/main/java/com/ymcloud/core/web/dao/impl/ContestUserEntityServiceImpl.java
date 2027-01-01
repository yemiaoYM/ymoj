package com.ymcloud.core.web.dao.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ymcloud.core.web.dao.ContestUserEntityService;
import com.ymcloud.core.web.mapper.ContestUserMapper;
import com.ymcloud.pojo.entity.ContestUser;
import com.ymcloud.pojo.vo.admin.ContestUserTableVO;
import com.ymcloud.pojo.vo.oj.ContestCountVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @PackageName: com.ymcloud.core.web.dao.impl
 * @ClassName: ContestUserEntityServiceImpl
 * @Author: Yemiao
 * @CreateTime: 2025-08-13  01:46
 * @Description: ContestUserEntityServiceImpl
 */
@Service
public class ContestUserEntityServiceImpl extends ServiceImpl<ContestUserMapper, ContestUser>
        implements ContestUserEntityService {

    /**
     * 根据比赛id列表查询每个比赛的参与人数
     * @param contestIds 比赛id列表
     * @return 每个比赛的参与人数
     */
    @Override
    public List<ContestCountVO> getCountByContestIds(List<Long> contestIds){
        return baseMapper.getCountByContestIds(contestIds);
    }

    /**
     * 分页查询指定比赛的参赛人员列表，汇总每人当前比赛提交数
     * @param page 分页参数
     * @param contestId 比赛 ID
     * @param keyword 按用户名、昵称或学校匹配的关键词，可为空
     * @return 参赛人员分页数据
     */
    @Override
    public Page<ContestUserTableVO> pageContestUsers(IPage<ContestUserTableVO> page, Long contestId, String keyword) {
        return baseMapper.pageContestUsers(page, contestId, keyword);
    }

}
