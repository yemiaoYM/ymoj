package com.ymcloud.core.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ymcloud.pojo.entity.ContestProblem;
import com.ymcloud.pojo.vo.oj.ContestProblemTableVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-08-14  22:46
 * @Description: ContestProblemMapper
 */
@Mapper
public interface ContestProblemMapper extends BaseMapper<ContestProblem> {

    /**
     * 获取比赛题目列表
     * @param contestId 比赛id
     * @param userId 用户id
     * @return 比赛题目列表
     */
    List<ContestProblemTableVO> getContestProblemList(@Param("contestId") Long contestId, @Param("userId") Long userId);

    /**
     * 将比赛内指定题目的展示编号暂存为按主键生成的唯一占位值，避免重排或压缩时触发唯一索引冲突
     * @param contestId 比赛 ID
     * @param problems 已校验的非空题目关联列表
     */
    void stageTemporaryDisplayIds(@Param("contestId") Long contestId,
                                  @Param("problems") List<ContestProblem> problems);

    /**
     * 使用单条 CASE 更新比赛内指定题目的展示编号
     * @param contestId 比赛 ID
     * @param problems 已校验的非空题目关联 ID 及目标展示编号列表
     */
    void updateDisplayIds(@Param("contestId") Long contestId,
                          @Param("problems") List<ContestProblem> problems);

    /**
     * 获取比赛当前最大展示编号，用于新增题目编号
     * @param contestId 比赛 ID
     * @return 最后一个题目关联
     * 空比赛为 null
     */
    ContestProblem getLastDisplayProblem(@Param("contestId") Long contestId);
}
