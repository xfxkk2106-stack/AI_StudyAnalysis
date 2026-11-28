package com.studyanalysis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyanalysis.entity.MinioConfig;
import com.studyanalysis.mapper.MinioConfigMapper;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * MinIO对象存储服务
 * 提供文件上传、删除等操作
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

    private final MinioConfigMapper minioConfigMapper;

    /**
     * 上传文件到MinIO
     *
     * @param file 上传的文件
     * @return 文件访问URL
     */
    public String uploadFile(MultipartFile file) {
        MinioConfig config = getMinioConfig();
        MinioClient client = getMinioClient();

        try {
            // 确保存储桶存在
            ensureBucket(client, config.getBucketName());

            // 生成唯一的文件名
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String objectName = "analysis/" + UUID.randomUUID().toString().replace("-", "") + extension;

            // 上传文件
            client.putObject(
                    PutObjectArgs.builder()
                            .bucket(config.getBucketName())
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            // 生成文件访问URL
            String url = config.getEndpoint() + "/" + config.getBucketName() + "/" + objectName;
            log.info("文件上传成功，objectName: {}, url: {}", objectName, url);
            return url;

        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 从MinIO下载文件并转为Base64
     *
     * @param url 文件访问URL
     * @return Base64编码的文件内容
     */
    public String downloadFileAsBase64(String url) {
        MinioConfig config = getMinioConfig();
        MinioClient client = getMinioClient();

        try {
            String prefix = config.getEndpoint() + "/" + config.getBucketName() + "/";
            if (url == null || !url.startsWith(prefix)) {
                throw new RuntimeException("无效的文件URL: " + url);
            }
            String objectName = url.substring(prefix.length());

            InputStream stream = client.getObject(
                    GetObjectArgs.builder()
                            .bucket(config.getBucketName())
                            .object(objectName)
                            .build()
            );

            byte[] bytes = stream.readAllBytes();
            stream.close();
            return Base64.getEncoder().encodeToString(bytes);

        } catch (Exception e) {
            log.error("文件下载失败，url: {}", url, e);
            throw new RuntimeException("文件下载失败: " + e.getMessage());
        }
    }

    /**
     * 从MinIO删除文件
     *
     * @param url 文件访问URL
     */
    public void deleteFile(String url) {
        MinioConfig config = getMinioConfig();
        MinioClient client = getMinioClient();

        try {
            // 从URL中提取objectName
            String prefix = config.getEndpoint() + "/" + config.getBucketName() + "/";
            if (url == null || !url.startsWith(prefix)) {
                log.warn("无效的文件URL: {}", url);
                return;
            }
            String objectName = url.substring(prefix.length());

            client.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(config.getBucketName())
                            .object(objectName)
                            .build()
            );
            log.info("文件删除成功，objectName: {}", objectName);

        } catch (Exception e) {
            log.error("文件删除失败，url: {}", url, e);
            throw new RuntimeException("文件删除失败: " + e.getMessage());
        }
    }

    /**
     * 获取MinIO客户端实例
     *
     * @return MinioClient
     */
    public MinioClient getMinioClient() {
        MinioConfig config = getMinioConfig();
        return MinioClient.builder()
                .endpoint(config.getEndpoint())
                .credentials(config.getAccessKey(), config.getSecretKey())
                .build();
    }

    /**
     * 获取启用的MinIO配置
     *
     * @return MinIO配置
     */
    private MinioConfig getMinioConfig() {
        LambdaQueryWrapper<MinioConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MinioConfig::getStatus, 1);
        wrapper.last("LIMIT 1");
        MinioConfig config = minioConfigMapper.selectOne(wrapper);
        if (config == null) {
            throw new RuntimeException("未找到有效的MinIO配置");
        }
        return config;
    }

    /**
     * 确保存储桶存在，不存在则创建
     *
     * @param client     MinIO客户端
     * @param bucketName 存储桶名称
     */
    private void ensureBucket(MinioClient client, String bucketName) throws Exception {
        boolean exists = client.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(bucketName)
                        .build()
        );
        if (!exists) {
            client.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(bucketName)
                            .build()
            );
            log.info("存储桶创建成功: {}", bucketName);
        }
    }
}
