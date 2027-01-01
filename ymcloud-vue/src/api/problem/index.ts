import request from '@/api/request';
import type {
  ProblemListQuery,
  ProblemTableVO,
  ProblemVO,
  AdminProblemPageQuery,
  AdminProblemVO,
  AdminProblemDetailVO,
  SpjCompileDTO,
  SpjCompileResult,
  ProblemDTO,
  ProblemCaseListVO,
  ProblemCasePublishDTO,
  RemoteProblemRequest,
  RemoteProblemDraft,
  LanguageTableVO,
} from '@/types/problem';
import type { ApiResult, PageVO } from '@/types';
import type {
  FileUploadInitDTO,
  FileUploadInitVO,
  FileUploadPartVO,
  StorageFileVO,
} from '@/types/storage';
import type { AxiosProgressEvent } from 'axios';

/**
 * 获取题目列表
 * @param params 题目列表信息
 * @returns 包含题目列表的完整响应
 */
export function getProblemTableList(params: ProblemListQuery) {
  return request<ApiResult<PageVO<ProblemTableVO>>>({
    url: '/public/problems',
    method: 'GET',
    params: {
      ...params,
      tagIds: params.tagIds.length ? params.tagIds.join(',') : undefined,
    }
  });
}

/**
 * 获取题目详情
 * @param id 题目ID
 * @returns 包含题目详情的完整响应
 */
export function getProblemDetail(id: string) {
  return request<ApiResult<ProblemVO>>({
    url: `/problem/${id}`,
    method: 'GET',
  });
}

/**
 * 获取随机题目
 * @returns 包含随机题目展示 ID 的完整响应
 */
export function getRandomProblem() {
  return request<ApiResult<string>>({
    url: '/problem/random',
    method: 'GET',
  });
}

/**
 * 获取管理员题目列表
 * @param params 查询参数
 * @returns 包含管理员题目列表的完整响应
 */
export function getAdminProblemList(params: AdminProblemPageQuery) {
  return request<ApiResult<PageVO<AdminProblemVO>>>({
    url: '/admin/problem/list',
    method: 'GET',
    params
  });
}

/**
 * 根据ID获取题目详情（管理员）
 * @param id 题目ID
 * @returns 包含题目详情（管理员）的完整响应
 */
export function getAdminProblemById(id: number) {
  return request<ApiResult<AdminProblemDetailVO>>({
    url: `/admin/problem/${id}`,
    method: 'GET',
  });
}

/**
 * 在 Worker 沙箱中检查 SPJ 编译，保留完整诊断供管理员修正
 * @param data 校验器语言和源码
 * @returns 包含 SPJ 编译结果和诊断信息的完整响应
 */
export function compileSpj(data: SpjCompileDTO) {
  return request<ApiResult<SpjCompileResult>>({
    url: '/admin/problem/spj/compile',
    method: 'POST',
    data,
    timeout: 50000,
  });
}

/**
 * 删除题目
 * @param ids 题目ID或ID数组
 * @returns 操作结果，不包含业务数据
 */
export function deleteProblemByIds(ids: number | number[]) {
  return request<ApiResult<void>>({
    url: `/admin/problem/${ids}`,
    method: 'DELETE',
  });
}

/**
 * 修改题目可见性
 * @param id 题目ID
 * @param visibility 手动可设置为公开或私有，比赛专属状态由引用关系维护
 * @returns 操作结果，不包含业务数据
 */
export function updateProblemVisibility(id: number, visibility: number) {
  return request<ApiResult<void>>({
    url: `/admin/problem/${id}/visibility`,
    method: 'PUT',
    params: { visibility }
  });
}

/**
 * 添加题目
 * @param problem 题目数据
 * @returns 包含新题目展示 ID 的完整响应
 */
export function addProblem(problem: ProblemDTO) {
  return request<ApiResult<string>>({
    url: '/admin/problem',
    method: 'POST',
    data: problem
  });
}

/**
 * 更新题目
 * @param problemId 题目数据库 ID
 * @param problem 题目数据
 * @returns 操作结果，不包含业务数据
 */
export function updateProblem(problemId: number, problem: ProblemDTO) {
  return request<ApiResult<void>>({
    url: `/admin/problem/${problemId}`,
    method: 'PUT',
    data: problem
  });
}

/**
 * 获取题目测试用例列表
 * @param problemId 题目ID
 * @returns 包含题目测试用例列表的完整响应
 */
export function getProblemTestCases(problemId: number) {
  return request<ApiResult<ProblemCaseListVO>>({
    url: `/admin/problem/${problemId}/testcases`,
    method: 'GET',
    skipErrorMessage: true
  });
}

/**
 * 初始化单个测试文件的秒传探测或分片上传会话
 * @param problemId 题目数据库 ID
 * @param data 文件名、大小与完整 SHA-256 摘要
 * @param signal 可选取消信号
 * @returns 包含秒传结果或分片会话参数的完整响应
 */
export function initTestCaseFile(problemId: number, data: FileUploadInitDTO, signal?: AbortSignal) {
  return request<ApiResult<FileUploadInitVO>>({
    url: `/admin/problem/${problemId}/testcases/files/init`,
    method: 'POST',
    data,
    signal,
    skipErrorMessage: true,
    timeout: 60000,
  });
}

/**
 * 单请求直传不超过分片阈值的单个测试文件
 * @param problemId 题目数据库 ID
 * @param data 包含单个 file 字段的表单数据
 * @param onUploadProgress 上传进度回调
 * @param signal 可选取消信号
 * @returns 包含已登记文件元数据的完整响应
 */
export function uploadTestCaseSingleFile(
  problemId: number,
  data: FormData,
  onUploadProgress?: (event: AxiosProgressEvent) => void,
  signal?: AbortSignal,
) {
  return request<ApiResult<StorageFileVO>>({
    url: `/admin/problem/${problemId}/testcases/files/upload`,
    method: 'POST',
    data,
    onUploadProgress,
    signal,
    skipErrorMessage: true,
    timeout: 120000,
  });
}

/**
 * 上传测试文件分片会话中的单个分片
 * @param problemId 题目数据库 ID
 * @param sessionId 分片会话主键
 * @param partNumber 分片序号，从 1 开始
 * @param data 包含单分片 file 字段的表单数据
 * @param onUploadProgress 分片上传进度回调
 * @param signal 可选取消信号
 * @returns 包含分片回执的完整响应
 */
export function uploadTestCasePart(
  problemId: number,
  sessionId: string,
  partNumber: number,
  data: FormData,
  onUploadProgress?: (event: AxiosProgressEvent) => void,
  signal?: AbortSignal,
) {
  return request<ApiResult<FileUploadPartVO>>({
    url: `/admin/problem/${problemId}/testcases/files/${sessionId}/parts/${partNumber}`,
    method: 'PUT',
    data,
    onUploadProgress,
    signal,
    skipErrorMessage: true,
    timeout: 180000,
  });
}

/**
 * 合并测试文件分片会话并登记文件记录
 * @param problemId 题目数据库 ID
 * @param sessionId 分片会话主键
 * @param signal 可选取消信号
 * @returns 包含合并后文件信息的完整响应
 */
export function completeTestCaseFile(problemId: number, sessionId: string, signal?: AbortSignal) {
  return request<ApiResult<StorageFileVO>>({
    url: `/admin/problem/${problemId}/testcases/files/${sessionId}/complete`,
    method: 'POST',
    signal,
    skipErrorMessage: true,
    timeout: 180000,
  });
}

/**
 * 按已上传测试文件主键批量发布或更新测试点清单
 * @param problemId 题目数据库 ID
 * @param data 编辑基线版本及成对测试点文件引用
 * @returns 包含新清单版本的完整响应
 */
export function publishTestCases(problemId: number, data: ProblemCasePublishDTO) {
  return request<ApiResult<number>>({
    url: `/admin/problem/${problemId}/testcases/publish`,
    method: 'POST',
    data,
    skipErrorMessage: true,
    timeout: 60000,
  });
}

/**
 * 下载测试用例文件
 * @param problemId 题目ID
 * @param fileId 文件主键
 * @param skipErrorMessage 是否由调用方展示错误
 * @returns 包含文件内容的完整响应
 */
export function downloadTestCaseFile(
  problemId: number,
  fileId: string,
  skipErrorMessage = false,
) {
  const params = {
    fileId
  };
  return request<Blob>({
    url: `/admin/problem/${problemId}/testcases/download`,
    method: 'GET',
    params,
    timeout: 5 * 60 * 1000,
    skipErrorMessage,
    responseType: 'blob'
  });
}

/**
 * 删除测试用例文件（支持单个或批量）
 * @param problemId 题目ID
 * @param version 编辑时的清单版本
 * @param names 测试点名称
 * @returns 发布后的清单版本
 */
export function deleteTestCaseFiles(problemId: number, version: number, names: string[]) {
  return request<ApiResult<number>>({
    url: `/admin/problem/${problemId}/testcases`,
    method: 'DELETE',
    params: { version },
    skipErrorMessage: true,
    data: names
  });
}

/**
 * 抓取远程题目草稿
 * @param data 请求业务数据
 * @returns 包含远程题目草稿的完整响应
 */
export function fetchRemoteProblem(data: RemoteProblemRequest) {
  return request<ApiResult<RemoteProblemDraft>>({
    url: '/admin/problem/remote',
    method: 'POST',
    data,
    timeout: 90000,
  });
}

/**
 * 获取语言列表
 * @returns 包含语言列表的完整响应
 */
export function getLanguageTableList() {
  return request<ApiResult<LanguageTableVO[]>>({
    url: '/public/languages',
    method: 'GET',
  });
}
