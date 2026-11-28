package com.studyanalysis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI配置实体
 */
@Data
@TableName("ai_config")
public class AiConfig {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 配置名称 */
    private String name;

    /** AI提供商（如openai、qianfan等） */
    private String provider;

    /** API密钥 */
    private String apiKey;

    /** API地址 */
    private String apiUrl;

    /** 模型名称 */
    private String model;

    /** 最大Token数 */
    private Integer maxTokens;

    /** 温度参数 */
    private BigDecimal temperature;

    /** 超时时间（秒） */
    private Integer timeout;

    /** 是否支持视觉：0-否，1-是 */
    private Integer supportsVision;

    /** 是否支持流式输出：0-否，1-是 */
    private Integer supportsStreaming;

    /** 状态：0-禁用，1-启用 */
    private Integer status;

    /** 是否默认配置：0-否，1-是 */
    private Integer isDefault;

    /** 配置类别：VISION-视觉模型，ANALYSIS-分析模型 */
    private String configCategory;

    /** 选择策略：RANDOM-随机分配，DEFAULT_FIRST-默认优先 */
    private String selectionStrategy;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
