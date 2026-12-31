package com.ymcloud.core.web.dao.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ymcloud.core.web.dao.UserAcproblemEntityService;
import com.ymcloud.core.web.mapper.UserAcproblemMapper;
import com.ymcloud.pojo.entity.UserAcproblem;
import com.ymcloud.pojo.query.oj.RankPageQuery;
import com.ymcloud.pojo.vo.oj.UserAcRankVO;
import com.ymcloud.pojo.vo.oj.UserRankVO;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * @PackageName: com.ymcloud.core.web.dao.impl
 * @ClassName: UserAcproblemEntityServiceImpl
 * @Author: Yemiao
 * @CreateTime: 2025-07-31  15:25
 * @Description: UserAcproblemEntityServiceImpl
 */
@Service
public class UserAcproblemEntityServiceImpl extends ServiceImpl<UserAcproblemMapper, UserAcproblem>
        implements UserAcproblemEntityService {

    /**
     * 按去重后的 AC 题目数降序查询前十名用户，同分按用户编号排序。
     * @return 用户 AC 排名，无 AC 记录时为空列表
     */
    @Override
    public List<UserAcRankVO> listUserAcRank() {
        return baseMapper.selectUserAcRank();
    }

    /**
     * 分页查询全站启用用户的排行榜，保留全局名次并在无结果或越界页跳过聚合查询
     * @param query 排名分页与搜索参数
     * @return 排行榜分页结果
     */
    @Override
    public Page<UserRankVO> pageUserRanks(RankPageQuery query) {
        String keyword = StrUtil.trimToNull(query.getKeyword());
        int pageNo = query.getPageNo();
        int pageSize = query.getPageSize();
        Page<UserRankVO> page = new Page<>(pageNo, pageSize);
        long total = baseMapper.countUserRanks(keyword);
        page.setTotal(total);
        long offset = (long) (pageNo - 1) * pageSize;
        if (total == 0 || offset >= total) {
            page.setRecords(Collections.emptyList());
            return page;
        }
        page.setRecords(baseMapper.selectUserRanks(keyword, offset, pageSize));
        return page;
    }
}
