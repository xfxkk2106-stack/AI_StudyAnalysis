package com.studyanalysis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyanalysis.entity.AiConfig;
import com.studyanalysis.mapper.AiConfigMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LangChain4j模型路由服务
 * 根据AI配置创建和缓存ChatLanguageModel实例
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelRouterService {

    private final AiConfigMapper aiConfigMapper;

    /** 模型实例缓存 */
    private final ConcurrentHashMap<Long, ChatLanguageModel> modelCache = new ConcurrentHashMap<>();

    /** 支持的AI提供商 */
    private static final String PROVIDER_OPENAI = "openai";
    private static final String PROVIDER_BAIDU = "baidu";
    private static final String PROVIDER_ZHIPU = "zhipu";

    /**
     * 获取ChatLanguageModel实例
     * 优先从缓存中获取，缓存未命中则根据配置创建新实例
     *
     * @param configId AI配置ID
     * @return ChatLanguageModel实例
     */
    public ChatLanguageModel getModel(Long configId) {
        return modelCache.computeIfAbsent(configId, id -> {
            AiConfig config = aiConfigMapper.selectById(id);
            if (config == null) {
                throw new RuntimeException("AI配置不存在，configId: " + id);
            }
            if (config.getStatus() == 0) {
                throw new RuntimeException("AI配置已禁用，configId: " + id);
            }
            return createModel(config);
        });
    }

    /**
     * 按类别获取模型（根据类别下的选择策略自动选模型）
     *
     * @param category 配置类别 (VISION / ANALYSIS)
     * @return ChatLanguageModel实例
     */
    public ChatLanguageModel getModelByCategory(String category) {
        // 读取该类别下的选择策略（取第一条记录的策略）
        LambdaQueryWrapper<AiConfig> strategyWrapper = new LambdaQueryWrapper<>();
        strategyWrapper.eq(AiConfig::getConfigCategory, category)
                .eq(AiConfig::getStatus, 1)
                .last("LIMIT 1");
        AiConfig strategyConfig = aiConfigMapper.selectOne(strategyWrapper);
        if (strategyConfig == null) {
            throw new RuntimeException("该类别下没有可用的AI配置: " + category);
        }

        String strategy = strategyConfig.getSelectionStrategy();
        AiConfig selectedConfig;

        if ("RANDOM".equals(strategy)) {
            // 随机分配：从该类别中随机选一条启用的配置
            selectedConfig = aiConfigMapper.selectRandomByCategory(category);
        } else {
            // 默认优先：先找默认配置，找不到用第一条启用的
            LambdaQueryWrapper<AiConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AiConfig::getConfigCategory, category)
                    .eq(AiConfig::getIsDefault, 1)
                    .eq(AiConfig::getStatus, 1)
                    .last("LIMIT 1");
            selectedConfig = aiConfigMapper.selectOne(wrapper);
            if (selectedConfig == null) {
                wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(AiConfig::getConfigCategory, category)
                        .eq(AiConfig::getStatus, 1)
                        .last("LIMIT 1");
                selectedConfig = aiConfigMapper.selectOne(wrapper);
            }
        }

        if (selectedConfig == null) {
            throw new RuntimeException("该类别下没有可用的AI配置: " + category);
        }

        log.info("按类别选择模型，category: {}, strategy: {}, configId: {}, model: {}",
                category, selectedConfig.getSelectionStrategy(), selectedConfig.getId(), selectedConfig.getModel());
        return getModel(selectedConfig.getId());
    }

    /**
     * 清除指定配置的模型缓存
     *
     * @param configId AI配置ID
     */
    public void clearCache(Long configId) {
        modelCache.remove(configId);
        log.info("模型缓存已清除，configId: {}", configId);
    }

    /**
     * 根据AI配置创建ChatLanguageModel实例
     *
     * @param config AI配置
     * @return ChatLanguageModel实例
     */
    private ChatLanguageModel createModel(AiConfig config) {
        String provider = config.getProvider().toLowerCase();
        log.info("创建模型实例，provider: {}, model: {}, configId: {}", provider, config.getModel(), config.getId());

        switch (provider) {
            case PROVIDER_OPENAI:
                return createOpenAiModel(config);
            case PROVIDER_BAIDU:
                return createBaiduModel(config);
            case PROVIDER_ZHIPU:
                return createZhipuModel(config);
            default:
                throw new RuntimeException("不支持的AI提供商: " + provider);
        }
    }

    /**
     * 创建OpenAI兼容模型实例
     * 适用于OpenAI及兼容接口（如自定义API代理）
     *
     * @param config AI配置
     * @return ChatLanguageModel实例
     */
    private ChatLanguageModel createOpenAiModel(AiConfig config) {
        OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .apiKey(config.getApiKey())
                .modelName(config.getModel());

        if (config.getApiUrl() != null && !config.getApiUrl().isEmpty()) {
            builder.baseUrl(config.getApiUrl());
        }
        if (config.getMaxTokens() != null) {
            builder.maxTokens(config.getMaxTokens());
        }
        if (config.getTemperature() != null) {
            builder.temperature(config.getTemperature().doubleValue());
        }
        if (config.getTimeout() != null) {
            builder.timeout(Duration.ofSeconds(config.getTimeout()));
        } else {
            builder.timeout(Duration.ofSeconds(300));
        }

        return builder.build();
    }

    /**
     * 创建百度文心模型实例
     * 使用OpenAI兼容接口接入
     *
     * @param config AI配置
     * @return ChatLanguageModel实例
     */
    private ChatLanguageModel createBaiduModel(AiConfig config) {
        // 百度文心通过OpenAI兼容接口接入
        OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .apiKey(config.getApiKey())
                .modelName(config.getModel());

        if (config.getApiUrl() != null && !config.getApiUrl().isEmpty()) {
            builder.baseUrl(config.getApiUrl());
        } else {
            builder.baseUrl("https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop");
        }
        if (config.getMaxTokens() != null) {
            builder.maxTokens(config.getMaxTokens());
        }
        if (config.getTemperature() != null) {
            builder.temperature(config.getTemperature().doubleValue());
        }
        if (config.getTimeout() != null) {
            builder.timeout(Duration.ofSeconds(config.getTimeout()));
        } else {
            builder.timeout(Duration.ofSeconds(300));
        }

        return builder.build();
    }

    /**
     * 创建智谱AI模型实例
     * 使用OpenAI兼容接口接入
     *
     * @param config AI配置
     * @return ChatLanguageModel实例
     */
    private ChatLanguageModel createZhipuModel(AiConfig config) {
        // 智谱AI通过OpenAI兼容接口接入
        OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .apiKey(config.getApiKey())
                .modelName(config.getModel());

        if (config.getApiUrl() != null && !config.getApiUrl().isEmpty()) {
            builder.baseUrl(config.getApiUrl());
        } else {
            builder.baseUrl("https://open.bigmodel.cn/api/paas/v4");
        }
        if (config.getMaxTokens() != null) {
            builder.maxTokens(config.getMaxTokens());
        }
        if (config.getTemperature() != null) {
            builder.temperature(config.getTemperature().doubleValue());
        }
        if (config.getTimeout() != null) {
            builder.timeout(Duration.ofSeconds(config.getTimeout()));
        } else {
            builder.timeout(Duration.ofSeconds(300));
        }

        return builder.build();
    }
}
