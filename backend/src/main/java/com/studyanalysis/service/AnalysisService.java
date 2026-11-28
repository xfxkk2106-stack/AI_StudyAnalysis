package com.studyanalysis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.studyanalysis.entity.AiConfig;
import com.studyanalysis.entity.AiSkill;
import com.studyanalysis.entity.AnalysisTask;
import com.studyanalysis.entity.SystemConfig;
import com.studyanalysis.mapper.AiConfigMapper;
import com.studyanalysis.mapper.AiSkillMapper;
import com.studyanalysis.mapper.AnalysisTaskMapper;
import com.studyanalysis.mapper.SystemConfigMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.output.TokenUsage;
import com.studyanalysis.mq.AnalysisTaskProducer;
import com.studyanalysis.websocket.NettyWebSocketServer;
import com.studyanalysis.websocket.WsMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 分析服务
 * 提供文件上传、AI分析、任务管理等功能
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final AnalysisTaskMapper analysisTaskMapper;
    private final AiSkillMapper aiSkillMapper;
    private final AiConfigMapper aiConfigMapper;
    private final SystemConfigMapper systemConfigMapper;
    private final MinioService minioService;
    private final ModelRouterService modelRouterService;
    private final CaseService caseService;
    private final ObjectMapper objectMapper;
    private final AnalysisTaskProducer analysisTaskProducer;
    private final NettyWebSocketServer webSocketServer;

    /**
     * 上传文件并创建分析任务
     *
     * @param files        上传的文件数组
     * @param title        任务标题
     * @param subject      学科
     * @param grade        年级
     * @param skillId      技能ID
     * @param aiConfigId   AI配置ID
     * @param analysisType 分析类型
     * @param description  任务描述
     * @param userId       用户ID
     * @return 任务ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> uploadAndAnalyze(MultipartFile[] files, String title, String subject, String grade,
                                   Long skillId, Long aiConfigId, String analysisType,
                                   String description, Long userId) {
        // 统一使用EXAM类型（不再区分分析类型）
        if (!StringUtils.hasText(analysisType)) {
            analysisType = "EXAM";
        }

        // 如果未指定skillId，使用默认技能
        if (skillId == null) {
            AiSkill defaultSkill = aiSkillMapper.selectOne(
                    new LambdaQueryWrapper<AiSkill>().eq(AiSkill::getIsDefault, 1).last("LIMIT 1"));
            if (defaultSkill != null) {
                skillId = defaultSkill.getId();
            }
        }

        // 如果未指定aiConfigId，使用ANALYSIS类别模型
        if (aiConfigId == null) {
            AiConfig selectedConfig = findConfigByCategory("ANALYSIS");
            if (selectedConfig != null) {
                aiConfigId = selectedConfig.getId();
            } else {
                AiConfig defaultConfig = aiConfigMapper.selectOne(
                        new LambdaQueryWrapper<AiConfig>().eq(AiConfig::getIsDefault, 1).last("LIMIT 1"));
                if (defaultConfig != null) {
                    aiConfigId = defaultConfig.getId();
                }
            }
        }

        if (skillId == null) {
            throw new RuntimeException("未指定AI技能且未找到默认技能，请先在后台配置默认技能");
        }
        if (aiConfigId == null) {
            throw new RuntimeException("未指定AI配置且未找到默认配置，请先在后台配置默认AI配置");
        }

        // 上传文件到MinIO
        List<String> fileUrls = new ArrayList<>();
        for (MultipartFile file : files) {
            if (!file.isEmpty()) {
                String url = minioService.uploadFile(file);
                fileUrls.add(url);
            }
        }

        if (fileUrls.isEmpty()) {
            throw new RuntimeException("请至少上传一个文件");
        }

        // 生成任务ID
        String taskId = UUID.randomUUID().toString().replace("-", "");

        // 创建分析任务
        AnalysisTask task = new AnalysisTask();
        task.setTaskId(taskId);
        task.setUserId(userId);
        task.setTitle(title);
        task.setSubject(subject);
        task.setGrade(grade);
        task.setSkillId(skillId);
        task.setAiConfigId(aiConfigId);
        task.setAnalysisType(analysisType);
        task.setDescription(description);
        task.setStatus("PENDING");
        task.setProgress(0);
        task.setCurrentStep("等待处理");
        try {
            task.setFileUrls(objectMapper.writeValueAsString(fileUrls));
        } catch (Exception e) {
            throw new RuntimeException("序列化文件URL失败", e);
        }
        task.setCreateTime(LocalDateTime.now());

        analysisTaskMapper.insert(task);
        log.info("分析任务创建成功，taskId: {}", taskId);

        // 发送到消息队列，RabbitMQ不可用时降级为@Async
        try {
            analysisTaskProducer.sendTask(taskId);
            log.info("任务已发送到消息队列, taskId: {}", taskId);
        } catch (Exception e) {
            log.warn("RabbitMQ不可用，降级为@Async执行, taskId: {}", taskId, e);
            analyzeAsync(taskId);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("taskId", taskId);
        result.put("status", "PENDING");
        result.put("fileUrls", fileUrls);
        result.put("createTime", task.getCreateTime());
        return result;
    }

    /**
     * 获取分析任务状态
     *
     * @param taskId 任务ID
     * @return 任务状态信息
     */
    public Map<String, Object> getAnalysisStatus(String taskId) {
        AnalysisTask task = getTaskByTaskId(taskId);

        Map<String, Object> status = new HashMap<>();
        status.put("taskId", task.getTaskId());
        status.put("status", task.getStatus());
        status.put("progress", task.getProgress());
        status.put("currentStep", task.getCurrentStep());
        status.put("errorMessage", task.getErrorMessage());
        status.put("createTime", task.getCreateTime());
        status.put("startTime", task.getStartTime());
        status.put("completeTime", task.getCompleteTime());
        return status;
    }

    /**
     * 获取分析结果
     *
     * @param taskId 任务ID
     * @return 完整的分析结果
     */
    public Map<String, Object> getAnalysisResult(String taskId) {
        AnalysisTask task = getTaskByTaskId(taskId);

        if ("PENDING".equals(task.getStatus()) || "RUNNING".equals(task.getStatus())) {
            throw new RuntimeException("分析任务尚未完成，当前状态: " + task.getStatus());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("taskId", task.getTaskId());
        result.put("title", task.getTitle());
        result.put("subject", task.getSubject());
        result.put("grade", task.getGrade());
        result.put("analysisType", task.getAnalysisType());
        result.put("description", task.getDescription());
        result.put("status", task.getStatus());
        // 将result JSON字符串解析为对象返回给前端
        if (task.getResult() != null) {
            try {
                result.put("result", objectMapper.readValue(task.getResult(), new TypeReference<Map<String, Object>>() {}));
            } catch (Exception e) {
                Map<String, Object> contentWrapper = new HashMap<>();
                contentWrapper.put("content", task.getResult());
                result.put("result", contentWrapper);
            }
        }
        result.put("inputTokens", task.getInputTokens());
        result.put("outputTokens", task.getOutputTokens());
        result.put("totalTokens", task.getTotalTokens());
        result.put("fileUrls", task.getFileUrls());
        result.put("errorMessage", task.getErrorMessage());
        result.put("createTime", task.getCreateTime());
        result.put("startTime", task.getStartTime());
        result.put("completeTime", task.getCompleteTime());
        return result;
    }

    /**
     * 获取分析任务列表（分页）
     *
     * @param userId       用户ID
     * @param page         页码
     * @param size         每页大小
     * @param subject      学科筛选
     * @param grade        年级筛选
     * @param status       状态筛选
     * @param analysisType 分析类型筛选
     * @param keyword      关键词搜索
     * @return 分页结果
     */
    public Map<String, Object> getAnalysisList(Long userId, int page, int size,
                                                String subject, String grade, String status,
                                                String analysisType, String keyword) {
        Page<AnalysisTask> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<AnalysisTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnalysisTask::getUserId, userId);

        if (StringUtils.hasText(subject)) {
            wrapper.eq(AnalysisTask::getSubject, subject);
        }
        if (StringUtils.hasText(grade)) {
            wrapper.eq(AnalysisTask::getGrade, grade);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(AnalysisTask::getStatus, status);
        }
        if (StringUtils.hasText(analysisType)) {
            wrapper.eq(AnalysisTask::getAnalysisType, analysisType);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(AnalysisTask::getTitle, keyword)
                    .or()
                    .like(AnalysisTask::getDescription, keyword)
            );
        }

        wrapper.orderByDesc(AnalysisTask::getCreateTime);

        Page<AnalysisTask> resultPage = analysisTaskMapper.selectPage(pageParam, wrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("records", resultPage.getRecords());
        result.put("total", resultPage.getTotal());
        result.put("page", resultPage.getCurrent());
        result.put("size", resultPage.getSize());
        result.put("pages", resultPage.getPages());
        return result;
    }

    /**
     * 删除分析任务
     *
     * @param taskId 任务ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnalysis(String taskId) {
        AnalysisTask task = getTaskByTaskId(taskId);

        // 删除MinIO中的文件
        if (StringUtils.hasText(task.getFileUrls())) {
            try {
                List<String> fileUrls = objectMapper.readValue(
                        task.getFileUrls(), new TypeReference<List<String>>() {});
                for (String url : fileUrls) {
                    try {
                        minioService.deleteFile(url);
                    } catch (Exception e) {
                        log.warn("删除MinIO文件失败，url: {}", url, e);
                    }
                }
            } catch (Exception e) {
                log.warn("解析文件URL列表失败", e);
            }
        }

        // 删除任务记录
        analysisTaskMapper.deleteById(task.getId());
        log.info("分析任务删除成功，taskId: {}", taskId);
    }

    /**
     * 重试失败的分析任务
     *
     * @param taskId 任务ID
     */
    public void retryAnalysis(String taskId) {
        AnalysisTask task = getTaskByTaskId(taskId);

        if (!"FAILED".equals(task.getStatus())) {
            throw new RuntimeException("只能重试失败的任务，当前状态: " + task.getStatus());
        }

        // 重置任务状态
        task.setStatus("PENDING");
        task.setProgress(0);
        task.setCurrentStep("等待处理");
        task.setErrorMessage(null);
        task.setResult(null);
        task.setInputTokens(null);
        task.setOutputTokens(null);
        task.setTotalTokens(null);
        task.setStartTime(null);
        task.setCompleteTime(null);
        analysisTaskMapper.updateById(task);

        log.info("分析任务重试，taskId: {}", taskId);

        // 发送到消息队列，RabbitMQ不可用时降级为@Async
        try {
            analysisTaskProducer.sendTask(taskId);
            log.info("重试任务已发送到消息队列, taskId: {}", taskId);
        } catch (Exception e) {
            log.warn("RabbitMQ不可用，降级为@Async执行, taskId: {}", taskId, e);
            analyzeAsync(taskId);
        }
    }

    /**
     * 异步执行分析（降级路径，当RabbitMQ不可用时使用）
     */
    @Async
    public void analyzeAsync(String taskId) {
        analyzeSync(taskId);
    }

    /**
     * 同步执行AI分析 — 四阶段管线
     * 阶段1: 视觉理解（VISION模型）
     * 阶段2: 初次分析（ANALYSIS模型）
     * 阶段3: 向量检索相似案例
     * 阶段4: 最终分析（ANALYSIS模型，注入相似案例）
     */
    public void analyzeSync(String taskId) {
        log.info("开始异步分析，taskId: {}", taskId);

        AnalysisTask task = getTaskByTaskId(taskId);

        // 更新任务状态为运行中
        task.setStatus("RUNNING");
        task.setProgress(5);
        task.setCurrentStep("正在准备分析");
        task.setStartTime(LocalDateTime.now());
        analysisTaskMapper.updateById(task);

        try {
            // 解析文件URL列表
            List<String> fileUrls = objectMapper.readValue(
                    task.getFileUrls(), new TypeReference<List<String>>() {});

            long totalInputTokens = 0;
            long totalOutputTokens = 0;

            // ========== 阶段1: 视觉理解 ==========
            updateProgress(task, 10, "阶段1: 视觉模型理解图片");

            AiSkill visionSkill = findDefaultSkillByCategory("VISION");
            if (visionSkill == null) {
                throw new RuntimeException("未找到默认的视觉理解Prompt，请在后台配置");
            }

            AiConfig visionConfig = findConfigByCategory("VISION");
            if (visionConfig == null) {
                throw new RuntimeException("未找到视觉模型配置，请在后台配置VISION类别的AI模型");
            }
            if (visionConfig.getSupportsVision() == null || visionConfig.getSupportsVision() != 1) {
                throw new RuntimeException("视觉模型（" + visionConfig.getModel() + "）不支持图片输入");
            }

            ChatLanguageModel visionModel = modelRouterService.getModel(visionConfig.getId());
            String visionPrompt = buildPrompt(visionSkill, task);

            // 构建包含图片的消息
            List<Content> visionContentList = new ArrayList<>();
            visionContentList.add(TextContent.from(visionPrompt));
            for (String fileUrl : fileUrls) {
                String base64 = minioService.downloadFileAsBase64(fileUrl);
                String mimeType = getMimeType(fileUrl);
                visionContentList.add(ImageContent.from(base64, mimeType));
            }
            UserMessage visionMessage = UserMessage.from(visionContentList);

            updateProgress(task, 20, "阶段1: 正在调用视觉模型");
            Response<AiMessage> visionResponse = visionModel.generate(visionMessage);
            String visionResult = extractJsonText(visionResponse.content().text());

            if (visionResponse.tokenUsage() != null) {
                totalInputTokens += safeTokenCount(visionResponse.tokenUsage().inputTokenCount());
                totalOutputTokens += safeTokenCount(visionResponse.tokenUsage().outputTokenCount());
            }
            log.info("阶段1完成，taskId: {}, visionResult length: {}", taskId, visionResult.length());

            // ========== 阶段2: 初次分析 ==========
            updateProgress(task, 30, "阶段2: 分析模型识别知识点和错因");

            AiSkill initialAnalysisSkill = findDefaultSkillByCategory("INITIAL_ANALYSIS");
            if (initialAnalysisSkill == null) {
                throw new RuntimeException("未找到默认的初次分析Prompt，请在后台配置INITIAL_ANALYSIS类别");
            }

            AiConfig analysisConfig = findConfigByCategory("ANALYSIS");
            if (analysisConfig == null) {
                throw new RuntimeException("未找到分析模型配置，请在后台配置ANALYSIS类别的AI模型");
            }

            ChatLanguageModel analysisModel = modelRouterService.getModel(analysisConfig.getId());

            // 构建初次分析的prompt，注入视觉理解结果
            String initialPrompt = initialAnalysisSkill.getContent()
                    .replace("{{vision_result}}", visionResult);

            updateProgress(task, 40, "阶段2: 正在调用分析模型");
            Response<AiMessage> initialResponse = analysisModel.generate(UserMessage.from(initialPrompt));
            String initialAnalysisResult = extractJsonText(initialResponse.content().text());

            if (initialResponse.tokenUsage() != null) {
                totalInputTokens += safeTokenCount(initialResponse.tokenUsage().inputTokenCount());
                totalOutputTokens += safeTokenCount(initialResponse.tokenUsage().outputTokenCount());
            }
            log.info("阶段2完成，taskId: {}", taskId);

            // 解析初次分析结果，提取向量检索所需字段
            Map<String, Object> initialAnalysisMap = parseJsonToMap(initialAnalysisResult);
            String subject = (String) initialAnalysisMap.getOrDefault("subject", task.getSubject());
            String queryText = (String) initialAnalysisMap.getOrDefault("query_text", "");
            @SuppressWarnings("unchecked")
            List<String> topics = (List<String>) initialAnalysisMap.getOrDefault("topics", java.util.Collections.emptyList());
            @SuppressWarnings("unchecked")
            List<String> possibleErrors = (List<String>) initialAnalysisMap.getOrDefault("possible_errors", java.util.Collections.emptyList());
            String questionType = (String) initialAnalysisMap.getOrDefault("question_type", "");

            // ========== 阶段3: 向量检索相似案例 ==========
            updateProgress(task, 50, "阶段3: 检索相似教学案例");

            int topK = 5;
            try {
                SystemConfig topKConfig = systemConfigMapper.selectOne(
                        new LambdaQueryWrapper<SystemConfig>()
                                .eq(SystemConfig::getConfigKey, "vector_search_top_k"));
                if (topKConfig != null) {
                    topK = Integer.parseInt(topKConfig.getConfigValue());
                }
            } catch (Exception e) {
                log.warn("读取top_k配置失败，使用默认值5: {}", e.getMessage());
            }

            List<Map<String, Object>> similarCases = caseService.searchSimilarCases(
                    subject, queryText, topics, possibleErrors, questionType, topK);

            log.info("阶段3完成，taskId: {}, 找到{}个相似案例", taskId, similarCases.size());

            // ========== 阶段4: 最终分析 ==========
            updateProgress(task, 60, "阶段4: 结合案例进行最终分析");

            AiSkill finalSkill = findDefaultSkillByCategory("FINAL_ANALYSIS");
            if (finalSkill == null) {
                // 降级：使用任务关联的skill
                finalSkill = aiSkillMapper.selectById(task.getSkillId());
            }
            if (finalSkill == null) {
                throw new RuntimeException("未找到默认的最终分析Prompt，请在后台配置FINAL_ANALYSIS类别");
            }

            // 格式化相似案例为文本
            String similarCasesText = formatSimilarCases(similarCases);

            // 构建最终分析prompt
            String finalPrompt = finalSkill.getContent()
                    .replace("{{vision_result}}", visionResult)
                    .replace("{{initial_analysis}}", initialAnalysisResult)
                    .replace("{{similar_cases}}", similarCasesText);
            if (StringUtils.hasText(task.getSubject())) {
                finalPrompt = finalPrompt.replace("{{subject}}", task.getSubject());
            }
            if (StringUtils.hasText(task.getGrade())) {
                finalPrompt = finalPrompt.replace("{{grade}}", task.getGrade());
            }

            // 使用同一个analysis模型（或任务指定的模型）
            ChatLanguageModel finalModel = analysisModel;
            if (task.getAiConfigId() != null && !task.getAiConfigId().equals(analysisConfig.getId())) {
                finalModel = modelRouterService.getModel(task.getAiConfigId());
            }

            updateProgress(task, 75, "阶段4: 正在调用分析模型生成报告");
            Response<AiMessage> finalResponse = finalModel.generate(UserMessage.from(finalPrompt));
            String finalResult = finalResponse.content().text();

            if (finalResponse.tokenUsage() != null) {
                totalInputTokens += safeTokenCount(finalResponse.tokenUsage().inputTokenCount());
                totalOutputTokens += safeTokenCount(finalResponse.tokenUsage().outputTokenCount());
            }
            log.info("阶段4完成，taskId: {}", taskId);

            // 保存结果
            updateProgress(task, 90, "正在保存分析结果");

            String resultJson;
            try {
                objectMapper.readTree(finalResult);
                resultJson = finalResult;
            } catch (Exception e) {
                Map<String, Object> resultWrapper = new HashMap<>();
                resultWrapper.put("content", finalResult);
                resultJson = objectMapper.writeValueAsString(resultWrapper);
            }

            task.setResult(resultJson);
            task.setInputTokens(totalInputTokens);
            task.setOutputTokens(totalOutputTokens);
            task.setTotalTokens(totalInputTokens + totalOutputTokens);
            task.setStatus("COMPLETED");
            task.setProgress(100);
            task.setCurrentStep("分析完成");
            task.setCompleteTime(LocalDateTime.now());
            analysisTaskMapper.updateById(task);

            log.info("分析任务完成，taskId: {}, 总tokens: {}", taskId, totalInputTokens + totalOutputTokens);

            // 推送WebSocket完成消息
            try {
                Map<String, Object> completeData = new HashMap<>();
                completeData.put("status", "COMPLETED");
                completeData.put("progress", 100);
                webSocketServer.sendToTask(taskId, WsMessage.complete(taskId, completeData));
            } catch (Exception wsEx) {
                log.debug("WebSocket完成消息推送失败, taskId: {}", taskId);
            }

        } catch (Exception e) {
            log.error("分析任务失败，taskId: {}", taskId, e);
            task.setStatus("FAILED");
            task.setErrorMessage(e.getMessage());
            task.setCompleteTime(LocalDateTime.now());
            analysisTaskMapper.updateById(task);

            // 推送WebSocket错误消息
            try {
                Map<String, Object> errorData = new HashMap<>();
                errorData.put("message", e.getMessage());
                webSocketServer.sendToTask(taskId, WsMessage.error(taskId, errorData));
            } catch (Exception wsEx) {
                log.debug("WebSocket错误消息推送失败, taskId: {}", taskId);
            }
        }
    }

    /**
     * 构建分析提示词
     *
     * @param skill AI技能
     * @param task  分析任务
     * @return 提示词
     */
    private String buildPrompt(AiSkill skill, AnalysisTask task) {
        String prompt = skill.getContent();

        // 替换模板变量
        if (StringUtils.hasText(task.getTitle())) {
            prompt = prompt.replace("{{title}}", task.getTitle());
        }
        if (StringUtils.hasText(task.getSubject())) {
            prompt = prompt.replace("{{subject}}", task.getSubject());
        }
        if (StringUtils.hasText(task.getGrade())) {
            prompt = prompt.replace("{{grade}}", task.getGrade());
        }
        if (StringUtils.hasText(task.getAnalysisType())) {
            prompt = prompt.replace("{{analysisType}}", task.getAnalysisType());
        }
        if (StringUtils.hasText(task.getDescription())) {
            prompt = prompt.replace("{{description}}", task.getDescription());
        }

        return prompt;
    }

    /**
     * 更新任务进度（同时推送WebSocket消息）
     *
     * @param task        分析任务
     * @param progress    进度百分比
     * @param currentStep 当前步骤
     */
    private void updateProgress(AnalysisTask task, int progress, String currentStep) {
        task.setProgress(progress);
        task.setCurrentStep(currentStep);
        analysisTaskMapper.updateById(task);

        // 推送WebSocket进度更新
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("progress", progress);
            data.put("message", currentStep);
            webSocketServer.sendToTask(task.getTaskId(),
                    WsMessage.progress(task.getTaskId(), data));
        } catch (Exception e) {
            log.debug("WebSocket推送失败(客户端可能未连接), taskId: {}", task.getTaskId());
        }
    }

    /**
     * 根据taskId获取任务
     *
     * @param taskId 任务ID
     * @return 分析任务
     */
    private AnalysisTask getTaskByTaskId(String taskId) {
        LambdaQueryWrapper<AnalysisTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnalysisTask::getTaskId, taskId);
        AnalysisTask task = analysisTaskMapper.selectOne(wrapper);
        if (task == null) {
            throw new RuntimeException("分析任务不存在，taskId: " + taskId);
        }
        return task;
    }

    /**
     * 根据类别查找合适的配置（策略感知，用于获取configId）
     */
    private AiConfig findConfigByCategory(String category) {
        // 读取该类别下的选择策略
        LambdaQueryWrapper<AiConfig> strategyWrapper = new LambdaQueryWrapper<>();
        strategyWrapper.eq(AiConfig::getConfigCategory, category)
                .eq(AiConfig::getStatus, 1)
                .last("LIMIT 1");
        AiConfig strategyConfig = aiConfigMapper.selectOne(strategyWrapper);
        if (strategyConfig == null) {
            return null;
        }

        String strategy = strategyConfig.getSelectionStrategy();
        if ("RANDOM".equals(strategy)) {
            // 随机分配
            return aiConfigMapper.selectRandomByCategory(category);
        }

        // 默认优先：先找默认配置
        LambdaQueryWrapper<AiConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiConfig::getConfigCategory, category)
                .eq(AiConfig::getIsDefault, 1)
                .eq(AiConfig::getStatus, 1)
                .last("LIMIT 1");
        AiConfig config = aiConfigMapper.selectOne(wrapper);
        if (config != null) {
            return config;
        }
        // 找第一条启用的配置
        wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiConfig::getConfigCategory, category)
                .eq(AiConfig::getStatus, 1)
                .last("LIMIT 1");
        return aiConfigMapper.selectOne(wrapper);
    }

    /**
     * 根据文件URL获取MIME类型
     */
    private String getMimeType(String url) {
        if (url == null) return "image/jpeg";
        String lower = url.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".bmp")) return "image/bmp";
        return "image/jpeg";
    }

    /**
     * 查找指定类别的默认Skill
     */
    private AiSkill findDefaultSkillByCategory(String category) {
        AiSkill skill = aiSkillMapper.selectOne(
                new LambdaQueryWrapper<AiSkill>()
                        .eq(AiSkill::getCategory, category)
                        .eq(AiSkill::getIsDefault, 1)
                        .eq(AiSkill::getStatus, 1)
                        .last("LIMIT 1"));
        if (skill == null) {
            skill = aiSkillMapper.selectOne(
                    new LambdaQueryWrapper<AiSkill>()
                            .eq(AiSkill::getCategory, category)
                            .eq(AiSkill::getStatus, 1)
                            .last("LIMIT 1"));
        }
        return skill;
    }

    /**
     * 从AI返回文本中提取JSON（处理可能的markdown代码块包裹）
     */
    private String extractJsonText(String text) {
        if (text == null) return "{}";
        String trimmed = text.trim();
        // 处理 ```json ... ``` 包裹
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    /**
     * 解析JSON字符串为Map
     */
    private Map<String, Object> parseJsonToMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("JSON解析失败: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    /**
     * 将相似案例列表格式化为文本，用于注入prompt
     */
    private String formatSimilarCases(List<Map<String, Object>> cases) {
        if (cases == null || cases.isEmpty()) {
            return "暂无相似教学案例参考。";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cases.size(); i++) {
            Map<String, Object> c = cases.get(i);
            sb.append("【案例").append(i + 1).append("】");
            sb.append("（相似度: ").append(c.getOrDefault("score", "N/A")).append("）\n");
            sb.append("学科: ").append(c.getOrDefault("subject", "")).append("\n");
            sb.append("知识点: ").append(c.getOrDefault("topics", "")).append("\n");
            sb.append("题型: ").append(c.getOrDefault("question_type", "")).append("\n");
            sb.append("难度: ").append(c.getOrDefault("difficulty", "")).append("\n");
            sb.append("错因: ").append(c.getOrDefault("possible_errors", "")).append("\n");
            sb.append("内容: ").append(c.getOrDefault("document", "")).append("\n\n");
        }
        return sb.toString();
    }

    /**
     * 安全获取token数量
     */
    private long safeTokenCount(Integer count) {
        return count != null ? count : 0;
    }
}
