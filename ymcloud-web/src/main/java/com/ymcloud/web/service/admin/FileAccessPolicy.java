package com.ymcloud.web.service.admin;

import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.constant.ProblemConstants;
import com.ymcloud.common.exception.file.FileException;
import com.ymcloud.core.security.domain.LoginUser;
import com.ymcloud.core.security.service.ResourceAccessService;
import com.ymcloud.core.security.utils.SecurityUtils;
import com.ymcloud.core.web.dao.AnnouncementEntityService;
import com.ymcloud.core.web.dao.ContestEntityService;
import com.ymcloud.core.web.dao.ContestProblemEntityService;
import com.ymcloud.core.web.dao.ProblemEntityService;
import com.ymcloud.pojo.entity.Announcement;
import com.ymcloud.pojo.entity.Contest;
import com.ymcloud.pojo.entity.ContestProblem;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.entity.Problem;
import com.ymcloud.pojo.enums.FileBizType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-11
 * @Description: 文件功能权限及题目、比赛归属边界，隐藏数据不通过通用文件入口扩大授权
 */
@Component
public class FileAccessPolicy {

    @Autowired
    private ResourceAccessService resourceAccess;

    @Autowired
    private ProblemEntityService problems;

    @Autowired
    private ContestEntityService contests;

    @Autowired
    private AnnouncementEntityService announcements;

    @Autowired
    private ContestProblemEntityService contestProblems;

    /**
     * 按正文所属资源检查展示权限，未绑定的草稿只允许创建人预览
     * @param file 登记的正文文件
     * @param contestId 当前比赛上下文，仅用于验证题目在该场比赛中可读
     */
    public void requireRead(FileInfo file, Long contestId) {
        if (file.getBizType() == FileBizType.GENERAL) {
            return;
        }
        if (file.getBizType() == FileBizType.TEST_DATA) {
            throw new FileException("文件不存在", HttpStatus.NOT_FOUND);
        }
        Long id = file.getBizId();
        if (id != null && file.getBizType() == FileBizType.ANNOUNCEMENT) {
            Announcement announcement = announcements.getById(id);
            if (announcement != null && Boolean.TRUE.equals(announcement.getStatus())) {
                return;
            }
        }
        var auth = SecurityUtils.getAuthentication();
        if (!(auth != null && auth.getPrincipal() instanceof LoginUser)) {
            if (id != null && contestId == null && file.getBizType() == FileBizType.PROBLEM) {
                Problem problem = problems.getById(id);
                if (problem != null && resourceAccess.effectiveVisibility(problem) == ProblemConstants.PUBLIC) {
                    return;
                }
            }
            throw new FileException("请登录后访问文件", HttpStatus.UNAUTHORIZED);
        }
        if (id == null) {
            require(SecurityUtils.getUserId().equals(file.getCreatedBy()));
        } else if (file.getBizType() == FileBizType.PROBLEM) {
            Problem problem = problems.getById(id);
            require(problem != null);
            if (contestId == null) {
                resourceAccess.requireReadProblem(problem);
            } else {
                Contest contest = contests.getById(contestId);
                require(contest != null && contestProblems.lambdaQuery()
                        .eq(ContestProblem::getContestId, contestId)
                        .eq(ContestProblem::getProblemId, id)
                        .exists());
                resourceAccess.requireContestContent(contest);
            }
        } else if (file.getBizType() == FileBizType.CONTEST) {
            Contest contest = contests.getById(id);
            require(contest != null);
            resourceAccess.requireContestAccess(contest);
        } else {
            require(file.getBizType() == FileBizType.ANNOUNCEMENT && announcements.getById(id) != null
                    && SecurityUtils.isAdmin());
        }
    }

    /**
     * 校验正文图片的新增或编辑权限，编辑已有资源还需检查归属
     * @param type 由上传端点确定的正文业务类别
     * @param id 已有业务记录主键，新建草稿时为空
     */
    public void requireImageUpload(FileBizType type, Long id) {
        switch (type) {
            case PROBLEM -> {
                resourceAccess.requireProblemManager();
                if (id != null) {
                    Problem problem = problems.getById(id);
                    require(problem != null && resourceAccess.canManageProblem(problem));
                }
            }
            case CONTEST -> {
                resourceAccess.requireContestManager();
                if (id != null) {
                    Contest contest = contests.getById(id);
                    require(contest != null && resourceAccess.canManageContest(contest));
                }
            }
            case ANNOUNCEMENT -> require(SecurityUtils.isAdmin()
                    && (id == null || announcements.getById(id) != null));
            default -> throw new FileException("不支持的正文业务类型", HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * 通用删除仅处理没有业务归属的普通文件
     * @param file 文件元数据
     * @return 是否允许通用删除
     */
    public boolean canDelete(FileInfo file) {
        return file != null && file.getBizType() == FileBizType.GENERAL
                && (file.getBizId() == null || Long.valueOf(0L).equals(file.getBizId()))
                && SecurityUtils.isAdmin();
    }

    /**
     * 校验通用删除入口
     * @param file 文件元数据
     */
    public void requireDelete(FileInfo file) {
        require(canDelete(file));
    }

    /**
     * 将功能或资源拒绝转换为统一鉴权异常
     * @param allowed 是否允许
     */
    private void require(boolean allowed) {
        if (!allowed) {
            throw new AccessDeniedException("访问权限不足");
        }
    }
}
