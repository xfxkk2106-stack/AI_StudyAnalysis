package com.studyanalysis.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * MinIO配置请求DTO
 */
@Data
public class MinioConfigDTO {

    /** 主键ID */
    private Long id;

    /** 服务端点地址 */
    @NotBlank(message = "端点地址不能为空")
    private String endpoint;

    /** 访问密钥 */
    @NotBlank(message = "访问密钥不能为空")
    private String accessKey;

    /** 秘密密钥 */
    @NotBlank(message = "秘密密钥不能为空")
    private String secretKey;

    /** 存储桶名称 */
    @NotBlank(message = "存储桶名称不能为空")
    private String bucketName;

    /** 区域 */
    private String region;

    /** 状态：0-禁用，1-启用 */
    private Integer status;
}
