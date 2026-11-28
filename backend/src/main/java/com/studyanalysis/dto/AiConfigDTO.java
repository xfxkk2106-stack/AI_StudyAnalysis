package com.studyanalysis.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * AI配置请求DTO
 */
@Data
public class AiConfigDTO {

    /** 主键ID（更新时必填） */
    private Long id;

    /** 配置名称 */
    @NotBlank(message = "配置名称不能为空")
    private String name;

    /** AI提供商 */
    @NotBlank(message = "AI提供商不能为空")
    private String provider;

    /** API密钥 */
    @NotBlank(message = "API密钥不能为空")
    private String apiKey;

    /** API地址 */
    @NotBlank(message = "API地址不能为空")
    private String apiUrl;

    /** 模型名称 */
    @NotBlank(message = "模型名称不能为空")
    private String model;

    /** 最大Token数 */
    @NotNull(message = "最大Token数不能为空")
    private Integer maxTokens;

    /** 温度参数 */
    @NotNull(message = "温度参数不能为空")
    private BigDecimal temperature;

    /** 超时时间（秒） */
    private Integer timeout;

    /** 是否支持视觉：0-否，1-是 */
    private Integer supportsVision;

    /** 是否支持流式输出：0-否，1-是 */
    private Integer supportsStreaming;

    /** 状态：0-禁用，1-启用 */
    @JsonDeserialize(using = BooleanToIntegerDeserializer.class)
    private Integer status;

    /** 是否默认配置：0-否，1-是 */
    @JsonDeserialize(using = BooleanToIntegerDeserializer.class)
    private Integer isDefault;

    /** 配置类别：VISION-视觉模型，ANALYSIS-分析模型 */
    private String configCategory;

    /** 选择策略：RANDOM-随机分配，DEFAULT_FIRST-默认优先 */
    private String selectionStrategy;
}
