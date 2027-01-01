package com.ymcloud.core.storage.client;

import com.ymcloud.core.storage.config.StorageClientConfig;
import com.ymcloud.core.storage.exception.S3StorageException;
import com.ymcloud.core.storage.model.UploadedPart;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.AbortMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompletedMultipartUpload;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListPartsRequest;
import software.amazon.awssdk.services.s3.model.ListPartsResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.NoSuchUploadException;
import software.amazon.awssdk.services.s3.model.Part;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.UploadPartRequest;

import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 基于 AWS SDK v2 同步 S3Client 的对象存储驱动实现
 */
public class S3StorageClient implements StorageClient {

    private static final DateTimeFormatter OBJECT_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM");

    private final StorageClientConfig config;
    private final S3Client s3Client;

    /**
     * 按不可变连接参数创建同步 S3 客户端和连接池
     * @param config 已校验的客户端连接参数
     */
    public S3StorageClient(StorageClientConfig config) {
        this.config = config;
        var credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(config.getAccessKey(), config.getSecretKey()));
        var serviceConfig = S3Configuration.builder()
                .pathStyleAccessEnabled(config.isPathStyle())
                .build();
        this.s3Client = S3Client.builder()
                .endpointOverride(config.getEndpoint())
                .region(Region.of(config.getRegion()))
                .credentialsProvider(credentials)
                .serviceConfiguration(serviceConfig)
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(ApacheHttpClient.builder()
                        .maxConnections(64)
                        .connectionTimeout(Duration.ofSeconds(10))
                        .socketTimeout(Duration.ofSeconds(120))
                        .connectionAcquisitionTimeout(Duration.ofSeconds(30)))
                .build();
    }

    /**
     * 返回当前客户端对应的配置参数
     * @return 客户端配置
     */
    public StorageClientConfig config() {
        return config;
    }

    /**
     * 返回所属存储配置标识
     * @return 存储配置标识
     */
    @Override
    public String configKey() {
        return config.getConfigKey();
    }

    /**
     * 为新物理对象生成不可变且唯一的对象键，避免复用旧键引发删除竞态
     * @param objectId 物理对象主键
     * @return 桶内对象键
     */
    @Override
    public String buildObjectKey(Long objectId) {
        String base = "obj/" + LocalDate.now().format(OBJECT_DATE_FORMAT) + "/" + objectId;
        return config.getPrefix().isEmpty() ? base : config.getPrefix() + "/" + base;
    }

    /**
     * 流式写入完整对象，零字节对象使用空请求体
     * @param objectKey 桶内对象键
     * @param input 调用方负责关闭的内容流
     * @param contentLength 精确字节长度
     * @param contentType 媒体类型
     */
    @Override
    public void putObject(String objectKey, InputStream input, long contentLength, String contentType) {
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .contentType(contentType)
                    .contentLength(contentLength)
                    .build();
            RequestBody body = contentLength == 0
                    ? RequestBody.empty()
                    : RequestBody.fromInputStream(input, contentLength);
            s3Client.putObject(request, body);
        } catch (RuntimeException e) {
            throw new S3StorageException("上传对象到存储服务失败", e);
        }
    }

    /**
     * 流式打开对象，由调用方负责关闭返回流
     * @param objectKey 桶内对象键
     * @return 对象内容输入流
     */
    @Override
    public InputStream openObject(String objectKey) {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .build();
            return s3Client.getObject(request);
        } catch (NoSuchKeyException e) {
            throw new S3StorageException("存储对象不存在", e);
        } catch (RuntimeException e) {
            throw new S3StorageException("读取存储对象失败", e);
        }
    }

    /**
     * 幂等删除物理对象，对象不存在时直接返回
     * @param objectKey 桶内对象键
     */
    @Override
    public void deleteObject(String objectKey) {
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .build();
            s3Client.deleteObject(request);
        } catch (NoSuchKeyException ignored) {
            // 目标对象已不存在，幂等视为删除完成
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return;
            }
            throw new S3StorageException("删除存储对象失败", e);
        } catch (RuntimeException e) {
            throw new S3StorageException("删除存储对象失败", e);
        }
    }

    /**
     * 初始化 S3 分片上传并返回 UploadId
     * @param objectKey 桶内对象键
     * @param contentType 媒体类型
     * @return S3 分片上传标识
     */
    @Override
    public String createMultipartUpload(String objectKey, String contentType) {
        try {
            CreateMultipartUploadRequest request = CreateMultipartUploadRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .contentType(contentType)
                    .build();
            return s3Client.createMultipartUpload(request).uploadId();
        } catch (RuntimeException e) {
            throw new S3StorageException("初始化分片上传失败", e);
        }
    }

    /**
     * 流式上传单个分片并返回 ETag
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     * @param partNumber 分片序号，从 1 开始
     * @param input 调用方负责关闭的分片内容流
     * @param partSize 分片精确字节长度
     * @return S3 返回的分片 ETag
     */
    @Override
    public String uploadPart(String objectKey, String uploadId, int partNumber, InputStream input, long partSize) {
        try {
            UploadPartRequest request = UploadPartRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .uploadId(uploadId)
                    .partNumber(partNumber)
                    .contentLength(partSize)
                    .build();
            RequestBody body = partSize == 0
                    ? RequestBody.empty()
                    : RequestBody.fromInputStream(input, partSize);
            return s3Client.uploadPart(request, body).eTag();
        } catch (RuntimeException e) {
            throw new S3StorageException("上传文件分片失败", e);
        }
    }

    /**
     * 分页读取 S3 分片会话下的全部权威分片，底层会话已失效或被清理时返回 null
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     * @return 按分片序号升序排列的已上传分片列表，会话不存在时返回 null
     */
    @Override
    public List<UploadedPart> listParts(String objectKey, String uploadId) {
        try {
            List<UploadedPart> result = new ArrayList<>();
            Integer marker = null;
            while (true) {
                ListPartsRequest.Builder builder = ListPartsRequest.builder()
                        .bucket(config.getBucket())
                        .key(objectKey)
                        .uploadId(uploadId);
                if (marker != null) {
                    builder.partNumberMarker(marker);
                }
                ListPartsResponse response = s3Client.listParts(builder.build());
                for (Part part : response.parts()) {
                    result.add(new UploadedPart(part.partNumber(), part.eTag(), part.size()));
                }
                if (!Boolean.TRUE.equals(response.isTruncated())) {
                    break;
                }
                marker = response.nextPartNumberMarker();
            }
            result.sort(Comparator.comparingInt(UploadedPart::getPartNumber));
            return result;
        } catch (NoSuchUploadException ignored) {
            return null;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return null;
            }
            throw new S3StorageException("查询已上传分片失败", e);
        } catch (RuntimeException e) {
            throw new S3StorageException("查询已上传分片失败", e);
        }
    }

    /**
     * 按分片序号升序合并全部分片生成最终对象
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     * @param parts 已上传分片列表
     */
    @Override
    public void completeMultipartUpload(String objectKey, String uploadId, List<UploadedPart> parts) {
        try {
            List<CompletedPart> completedParts = parts.stream()
                    .sorted(Comparator.comparingInt(UploadedPart::getPartNumber))
                    .map(part -> CompletedPart.builder()
                            .partNumber(part.getPartNumber())
                            .eTag(part.getEtag())
                            .build())
                    .toList();
            CompleteMultipartUploadRequest request = CompleteMultipartUploadRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .uploadId(uploadId)
                    .multipartUpload(CompletedMultipartUpload.builder().parts(completedParts).build())
                    .build();
            s3Client.completeMultipartUpload(request);
        } catch (RuntimeException e) {
            throw new S3StorageException("合并文件分片失败", e);
        }
    }

    /**
     * 幂等中止未完成的分片上传，会话不存在时直接返回
     * @param objectKey 桶内对象键
     * @param uploadId 分片上传标识
     */
    @Override
    public void abortMultipartUpload(String objectKey, String uploadId) {
        try {
            AbortMultipartUploadRequest request = AbortMultipartUploadRequest.builder()
                    .bucket(config.getBucket())
                    .key(objectKey)
                    .uploadId(uploadId)
                    .build();
            s3Client.abortMultipartUpload(request);
        } catch (NoSuchUploadException ignored) {
            // 分片会话已不存在，幂等视为中止完成
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return;
            }
            throw new S3StorageException("中止分片上传失败", e);
        } catch (RuntimeException e) {
            throw new S3StorageException("中止分片上传失败", e);
        }
    }

    /**
     * 关闭底层 S3Client 及 Apache HTTP 连接池
     */
    @Override
    public void close() {
        s3Client.close();
    }
}
