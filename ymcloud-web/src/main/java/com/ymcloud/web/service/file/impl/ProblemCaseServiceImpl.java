package com.ymcloud.web.service.file.impl;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.ymcloud.common.constant.HttpStatus;
import com.ymcloud.common.constant.ProblemConstants;
import com.ymcloud.common.exception.problem.ProblemException;
import com.ymcloud.common.exception.problem.ProblemNotExistException;
import com.ymcloud.core.security.service.ResourceAccessService;
import com.ymcloud.core.security.utils.SecurityUtils;
import com.ymcloud.core.web.dao.FileEntityService;
import com.ymcloud.core.web.dao.ProblemCaseEntityService;
import com.ymcloud.core.web.dao.ProblemEntityService;
import com.ymcloud.pojo.bo.FileUploadBO;
import com.ymcloud.pojo.bo.OpenedFile;
import com.ymcloud.pojo.bo.problem.ProblemCaseManifest;
import com.ymcloud.pojo.bo.problem.ProblemCaseManifest.Entry;
import com.ymcloud.pojo.bo.problem.ProblemCaseManifest.FileRef;
import com.ymcloud.pojo.dto.admin.FileUploadInitDTO;
import com.ymcloud.pojo.dto.admin.ProblemCasePublishDTO;
import com.ymcloud.pojo.entity.FileInfo;
import com.ymcloud.pojo.entity.Problem;
import com.ymcloud.pojo.entity.ProblemCase;
import com.ymcloud.pojo.enums.FileBizType;
import com.ymcloud.pojo.vo.admin.AdminFileVO;
import com.ymcloud.pojo.vo.admin.FileUploadInitVO;
import com.ymcloud.pojo.vo.admin.FileUploadPartVO;
import com.ymcloud.pojo.vo.admin.ProblemCaseListVO;
import com.ymcloud.web.service.file.FileService;
import com.ymcloud.web.service.file.ProblemCaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-11-19
 * @Description: 委托统一文件服务完成测试点去重与分片上传，并通过乐观锁发布题目测试数据清单
 */
@Service
public class ProblemCaseServiceImpl implements ProblemCaseService {

    private static final String EDIT_CONFLICT = "测试数据已更新，请刷新后重新提交";

    @Autowired
    private ProblemCaseEntityService problemCaseEntityService;

    @Autowired
    private ProblemEntityService problemEntityService;

    @Autowired
    private FileEntityService fileEntityService;

    @Autowired
    private FileService fileService;

    @Autowired
    private ResourceAccessService access;

    @Autowired
    private TransactionTemplate transaction;

    /**
     * 查询最新发布记录
     * @param problemId 题目主键
     * @return 当前清单行，未发布时为空
     */
    @Override
    public ProblemCase current(Long problemId) {
        return problemCaseEntityService.getById(problemId);
    }

    /**
     * 验证管理归属，从同一行构造列表和编辑基线
     * @param problemId 题目主键
     * @return 测试点与版本
     */
    @Override
    public ProblemCaseListVO list(Long problemId) {
        Problem problem = requireManager(problemId);
        ProblemCase row = current(problemId);
        ProblemCaseListVO view = new ProblemCaseListVO();
        view.setProblemCode(problem.getProblemId());
        view.setProblemTitle(problem.getTitle());
        if (row == null) {
            view.setCases(List.of());
        } else {
            view.setCases(JSON.parseObject(row.getManifest(), ProblemCaseManifest.class).getCases());
            view.setVersion(row.getVersion());
        }
        return view;
    }

    /**
     * 初始化单个测试文件的秒传探测或分片上传会话
     * @param problemId 题目主键
     * @param init 文件名、大小与完整 SHA-256 摘要
     * @return 秒传结果或分片会话参数
     */
    @Override
    public FileUploadInitVO initCaseFile(Long problemId, FileUploadInitDTO init) {
        requireManager(problemId);
        validateFilename(init.getFileName());
        FileUploadBO request = FileUploadBO.builder()
                .fileName(init.getFileName())
                .contentType(MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .bizType(FileBizType.TEST_DATA)
                .bizId(problemId)
                .uploaderId(SecurityUtils.getUserId())
                .build();
        return fileService.initUpload(request, init, ProblemConstants.MAX_TEST_CASE_FILE_SIZE);
    }

    /**
     * 单请求直传单个测试数据文件并自动按物理对象去重
     * @param problemId 题目主键
     * @param file 单个 .in 或 .out 文件
     * @return 已登记的文件信息
     */
    @Override
    public AdminFileVO uploadCaseFile(Long problemId, MultipartFile file) {
        requireManager(problemId);
        String filename = file.getOriginalFilename();
        validateFilename(filename);
        if (file.getSize() < 0 || file.getSize() > ProblemConstants.MAX_TEST_CASE_FILE_SIZE) {
            throw new ProblemException("单个文件大小不能超过50MB", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        FileUploadBO request = FileUploadBO.builder()
                .fileName(filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .bizType(FileBizType.TEST_DATA)
                .bizId(problemId)
                .uploaderId(SecurityUtils.getUserId())
                .build();
        try (InputStream input = file.getInputStream()) {
            FileInfo saved = fileService.upload(request, input, file.getSize());
            return BeanUtil.copyProperties(saved, AdminFileVO.class);
        } catch (IOException e) {
            throw new ProblemException("读取测试文件失败", e);
        }
    }

    /**
     * 上传测试数据分片会话中的单个分片
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @param partNumber 分片序号，从 1 开始
     * @param chunk 分片内容
     * @return 已保存的分片回执
     */
    @Override
    public FileUploadPartVO uploadCasePart(Long problemId, Long sessionId, int partNumber, MultipartFile chunk) {
        requireManager(problemId);
        try (InputStream input = chunk.getInputStream()) {
            return fileService.uploadPart(sessionId, partNumber, SecurityUtils.getUserId(), input, chunk.getSize());
        } catch (IOException e) {
            throw new ProblemException("读取测试分片失败", e);
        }
    }

    /**
     * 合并测试数据分片并返回已登记文件信息
     * @param problemId 题目主键
     * @param sessionId 会话主键
     * @return 合并完成的文件信息
     */
    @Override
    public AdminFileVO completeCaseFile(Long problemId, Long sessionId) {
        requireManager(problemId);
        FileInfo completed = fileService.completeUpload(sessionId, SecurityUtils.getUserId());
        if (completed.getBizType() != FileBizType.TEST_DATA || !problemId.equals(completed.getBizId())) {
            throw new ProblemException("测试文件归属与当前题目不一致", HttpStatus.BAD_REQUEST);
        }
        return BeanUtil.copyProperties(completed, AdminFileVO.class);
    }

    /**
     * 中止未完成的测试数据分片上传会话
     * @param problemId 题目主键
     * @param sessionId 会话主键
     */
    @Override
    public void abortCaseFile(Long problemId, Long sessionId) {
        requireManager(problemId);
        fileService.abortUpload(sessionId, SecurityUtils.getUserId());
    }

    /**
     * 核验全部测试文件归属与服务端权威摘要后，通过乐观锁提交完整测试点清单
     * @param problemId 题目主键
     * @param request 编辑基线与成对测试点文件主键
     * @return 已提交的清单版本
     */
    @Override
    public Long publish(Long problemId, ProblemCasePublishDTO request) {
        Map<String, Entry> entries = editable(problemId, request.getVersion());
        Set<String> seenNames = new HashSet<>();
        Set<Long> fileIds = new HashSet<>();
        for (ProblemCasePublishDTO.CaseItem item : request.getCases()) {
            String name = item.getName();
            validateCaseName(name);
            if (!seenNames.add(name)) {
                throw new ProblemException("存在重复测试点：" + name, HttpStatus.BAD_REQUEST);
            }
            fileIds.add(item.getInputFileId());
            fileIds.add(item.getOutputFileId());
        }

        List<FileInfo> files = fileEntityService.listByIds(fileIds);
        if (files.size() != fileIds.size()) {
            throw new ProblemException("部分测试文件不存在或尚未上传完成", HttpStatus.BAD_REQUEST);
        }
        Map<Long, FileInfo> fileMap = files.stream()
                .collect(Collectors.toMap(FileInfo::getId, file -> file));
        for (FileInfo file : files) {
            if (file.getBizType() != FileBizType.TEST_DATA || !problemId.equals(file.getBizId())) {
                throw new ProblemException("测试文件不属于当前题目", HttpStatus.BAD_REQUEST);
            }
            if (file.getFileSize() > ProblemConstants.MAX_TEST_CASE_FILE_SIZE) {
                throw new ProblemException("单个测试文件不能超过50MB", HttpStatus.PAYLOAD_TOO_LARGE);
            }
        }

        for (ProblemCasePublishDTO.CaseItem item : request.getCases()) {
            Entry entry = entries.computeIfAbsent(item.getName(), ignored -> new Entry());
            entry.setName(item.getName());
            entry.setInput(toFileRef(fileMap.get(item.getInputFileId())));
            entry.setOutput(toFileRef(fileMap.get(item.getOutputFileId())));
        }
        return commitManifest(problemId, request.getVersion(), entries);
    }

    /**
     * 发布删除后的清单，空清单保留主键和递增版本
     * @param problemId 题目主键
     * @param version 客户端编辑基线
     * @param names 删除的测试点名称
     * @return 已提交的新版本
     */
    @Override
    public Long delete(Long problemId, Long version, List<String> names) {
        Map<String, Entry> entries = editable(problemId, version);
        if (names == null || names.isEmpty()) {
            throw new ProblemException("请选择待删除的测试点", HttpStatus.BAD_REQUEST);
        }
        for (String name : names) {
            if (entries.remove(name) == null) {
                throw new ProblemException("待删除的测试点不存在或重复", HttpStatus.BAD_REQUEST);
            }
        }
        return commitManifest(problemId, version, entries);
    }

    /**
     * 按不可变文件身份打开测试文件句柄，旧清单在途判题不受新发布影响
     * @param problemId 所属题目
     * @param fileId 文件主键
     * @return 调用方负责关闭的文件句柄
     */
    @Override
    public OpenedFile openFile(Long problemId, Long fileId) {
        FileInfo file = fileEntityService.getById(fileId);
        if (file == null || file.getBizType() != FileBizType.TEST_DATA || !problemId.equals(file.getBizId())) {
            throw new ProblemException("测试文件不存在", HttpStatus.NOT_FOUND);
        }
        return fileService.openDirect(file);
    }

    /**
     * 校验题目归属后打开管理员选定的测试文件句柄
     * @param problemId 所属题目
     * @param fileId 文件主键
     * @return 调用方负责关闭的文件句柄
     */
    @Override
    public OpenedFile openManagedFile(Long problemId, Long fileId) {
        requireManager(problemId);
        return openFile(problemId, fileId);
    }

    /**
     * 从服务端已落库文件元数据构造清单文件引用
     * @param file 逻辑文件记录
     * @return 不可变清单引用
     */
    private FileRef toFileRef(FileInfo file) {
        if (!StringUtils.hasText(file.getSha256())) {
            throw new ProblemException("测试文件校验摘要缺失，请重新上传", HttpStatus.ERROR);
        }
        FileRef ref = new FileRef();
        ref.setFileId(file.getId());
        ref.setSize(Math.toIntExact(file.getFileSize()));
        ref.setSha256(file.getSha256());
        return ref;
    }

    /**
     * 验证当前用户对题目的管理权限并返回题目记录
     * @param problemId 题目主键
     * @return 已校验归属的题目实体
     */
    private Problem requireManager(Long problemId) {
        Problem problem = problemEntityService.getById(problemId);
        if (problem == null) {
            throw new ProblemNotExistException();
        }
        access.requireManageProblem(problem);
        return problem;
    }

    /**
     * 准备指定编辑基线上的条目索引
     * @param problemId 题目主键
     * @param version 客户端打开清单时的版本
     * @return 以测试点名称索引的可编辑条目
     */
    private Map<String, Entry> editable(Long problemId, Long version) {
        ProblemCaseListVO view = list(problemId);
        if (!Objects.equals(version, view.getVersion())) {
            throw new ProblemException(EDIT_CONFLICT, HttpStatus.CONFLICT);
        }
        Map<String, Entry> entries = new HashMap<>();
        for (Entry entry : view.getCases()) {
            entries.put(entry.getName(), entry);
        }
        return entries;
    }

    /**
     * 以客户端编辑基线通过乐观锁提交有序清单
     * @param problemId 题目主键
     * @param version 客户端编辑基线，首次发布为空
     * @param entries 待发布的完整测试点映射
     * @return 提交成功的新清单版本
     */
    private Long commitManifest(Long problemId, Long version, Map<String, Entry> entries) {
        ProblemCaseManifest manifest = new ProblemCaseManifest();
        manifest.setCases(entries.values().stream()
                .sorted(Comparator.comparing(entry -> entry.getName() + ".in"))
                .toList());
        ProblemCase row = new ProblemCase();
        row.setProblemId(problemId);
        row.setVersion(version);
        row.setManifest(JSON.toJSONString(manifest));
        return transaction.execute(status -> {
            if (version == null) {
                row.setVersion(1L);
                try {
                    if (!problemCaseEntityService.save(row)) {
                        throw new ProblemException("保存测试清单失败");
                    }
                } catch (DuplicateKeyException e) {
                    throw new ProblemException(EDIT_CONFLICT, HttpStatus.CONFLICT, e);
                }
            } else if (!problemCaseEntityService.updateById(row)) {
                throw new ProblemException(EDIT_CONFLICT, HttpStatus.CONFLICT);
            }
            return row.getVersion();
        });
    }

    /**
     * 校验带扩展名的测试文件名
     * @param filename 原始文件名
     */
    private void validateFilename(String filename) {
        if (filename == null || filename.isBlank() || filename.length() > 200
                || (!filename.endsWith(".in") && !filename.endsWith(".out"))) {
            throw new ProblemException("只支持 .in 和 .out 测试数据文件", HttpStatus.BAD_REQUEST);
        }
        validateCaseName(filename.substring(0, filename.lastIndexOf('.')));
    }

    /**
     * 校验测试点基础名称，禁止路径分隔与控制字符
     * @param name 测试点名称
     */
    private void validateCaseName(String name) {
        if (name == null || name.isBlank() || name.length() > 196
                || name.equals(".") || name.equals("..")
                || name.contains("/") || name.contains("\\") || name.contains(":")) {
            throw new ProblemException("测试点名称无效", HttpStatus.BAD_REQUEST);
        }
        for (int index = 0; index < name.length(); index++) {
            if (Character.isISOControl(name.charAt(index))) {
                throw new ProblemException("测试点名称包含非法控制字符", HttpStatus.BAD_REQUEST);
            }
        }
    }
}
