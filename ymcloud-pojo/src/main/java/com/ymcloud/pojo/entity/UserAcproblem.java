package com.ymcloud.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @Author: Yemiao
 * @CreateTime: 2025-07-30
 * @Description: 用户普通练习通过题目记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAcproblem {

    /**
     * 主键 ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 首次通过的提交主键
     */
    private Long submissionId;

    /**
     * 用户主键
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 题目内部主键
     */
    private Long problemId;

    /**
     * 题目展示编号，例如 YMOJ-1001
     */
    private String displayId;

    /**
     * 记录创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 记录更新时间
     */
    private LocalDateTime updatedTime;
}
