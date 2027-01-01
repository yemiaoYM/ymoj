package com.ymcloud.core.web.dao.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ymcloud.core.web.dao.ContestProblemEntityService;
import com.ymcloud.core.web.mapper.ContestProblemMapper;
import com.ymcloud.pojo.entity.ContestProblem;
import com.ymcloud.pojo.vo.oj.ContestProblemTableVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-14  22:48
 * @Description: ContestProblemEntityServiceImpl
 */
@Service
public class ContestProblemEntityServiceImpl extends ServiceImpl<ContestProblemMapper, ContestProblem>
        implements ContestProblemEntityService {

    /**
     * 获取比赛题目列表
     * @param contestId 比赛id
     * @param userId 用户id
     * @return 比赛题目列表
     */
    @Override
    public List<ContestProblemTableVO> getContestProblemList(Long contestId, Long userId) {
        return getBaseMapper().getContestProblemList(contestId, userId);
    }

    /**
     * 分两阶段更新比赛题目展示编号，先暂存主键占位值再写入目标字母，避免触发唯一索引冲突
     * 调用方须已在事务中锁定比赛并校验完整集合
     * @param contestId 已锁定的比赛 ID
     * @param problems 已校验的非空题目关联 ID 及目标展示编号列表
     */
    @Override
    public void updateDisplayIds(Long contestId, List<ContestProblem> problems) {
        baseMapper.stageTemporaryDisplayIds(contestId, problems);
        baseMapper.updateDisplayIds(contestId, problems);
    }

    /**
     * 获取比赛当前最大展示编号，用于新增题目编号
     * @param contestId 比赛 ID
     * @return 最后一个题目关联
     * 空比赛为 null
     */
    @Override
    public ContestProblem getLastDisplayProblem(Long contestId) {
        return baseMapper.getLastDisplayProblem(contestId);
    }
}
