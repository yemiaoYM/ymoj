import type { FileBizTypeCode } from '@/constants/file';

/**
 * 后台文件信息
 */
export type StorageFileVO = {
  /**
   * 文件主键，超出安全整数范围时由后端序列化为字符串
   */
  id: string | number;
  fileName: string;
  originalName: string;
  fileSuffix: string;
  fileType: string | null;
  fileSize: number | null;
  bizType: FileBizTypeCode;
  bizId: string | number | null;
  service: string;
  createdBy: string | number | null;
  /**
   * 格式：yyyy-MM-dd HH:mm:ss
   */
  createdTime: string | null;
};

/**
 * 文件查询条件
 */
export type FilePageQuery = {
  /**
   * 页码，从 1 开始
   */
  pageNum: number;
  pageSize: number;
  fileName?: string | null;
  bizType?: FileBizTypeCode | null;
  storageKey?: string | null;
};

/**
 * 文件秒传与分片上传初始化参数
 */
export type FileUploadInitDTO = {
  fileName: string;
  contentType?: string | null;
  fileSize: number;
  sha256: string;
};

/**
 * 文件秒传或分片上传初始化响应
 */
export type FileUploadInitVO = {
  status: 'INSTANT' | 'DIRECT' | 'RESUME' | 'UPLOADING';
  sessionId: string | null;
  chunkSize: number | null;
  totalParts: number | null;
  uploadedParts: number[] | null;
  file: StorageFileVO | null;
};

/**
 * 单分片上传回执
 */
export type FileUploadPartVO = {
  partNumber: number;
  etag: string;
};

/**
 * 保存存储配置参数
 */
export type StorageConfigDTO = {
  id?: string;
  /**
   * 存储配置唯一标识
   */
  configKey: string;
  driverType: 'S3';
  endpoint: string;
  isHttps: 'Y' | 'N';
  pathStyle: boolean;
  region: string;
  bucketName: string;
  prefix: string | null;
  domain: string | null;
  accessKey?: string | null;
  secretKey?: string | null;
  remark?: string | null;
};

/**
 * 存储配置，不包含访问凭据
 */
export type StorageConfigVO = {
  id: string;
  /**
   * 存储配置唯一标识
   */
  configKey: string;
  driverType: 'S3';
  endpoint: string;
  isHttps: 'Y' | 'N';
  pathStyle: boolean;
  region: string;
  bucketName: string;
  prefix: string | null;
  domain: string | null;
  remark: string | null;
  status: 'Y' | 'N';
  referenced?: boolean | null;
  credentialConfigured: boolean;
};
