package com.studyanalysis.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.studyanalysis.dto.AiConfigDTO;
import com.studyanalysis.dto.MinioConfigDTO;
import com.studyanalysis.dto.SkillDTO;
import com.studyanalysis.entity.*;
import com.studyanalysis.mapper.*;
import java.util.Map;
import com.studyanalysis.config.Result;
import com.studyanalysis.utils.ResultUtil;
import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理员服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final AiConfigMapper aiConfigMapper;
    private final AiSkillMapper aiSkillMapper;
    private final MinioConfigMapper minioConfigMapper;
    private final SysUserMapper sysUserMapper;
    private final AnalysisTaskMapper analysisTaskMapper;
    private final SystemConfigMapper systemConfigMapper;
    private final PasswordEncoder passwordEncoder;
    private final ModelRouterService modelRouterService;

    // ==================== AI配置管理 ====================

    /**
     * 获取AI配置列表
     */
    public Result<Page<AiConfig>> getAiConfigList(Integer pageNum, Integer pageSize, String keyword, String category) {
        Page<AiConfig> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AiConfig> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(category)) {
            wrapper.eq(AiConfig::getConfigCategory, category);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(AiConfig::getName, keyword)
                    .or()
                    .like(AiConfig::getProvider, keyword)
                    .or()
                    .like(AiConfig::getModel, keyword));
        }
        wrapper.orderByDesc(AiConfig::getCreateTime);
        aiConfigMapper.selectPage(page, wrapper);
        return ResultUtil.success(page);
    }

    /**
     * 创建AI配置
     */
    @Transactional
    public Result<AiConfig> createAiConfig(AiConfigDTO dto) {
        AiConfig config = new AiConfig();
        BeanUtils.copyProperties(dto, config);
        config.setCreateTime(LocalDateTime.now());
        config.setUpdateTime(LocalDateTime.now());
        if (config.getStatus() == null) {
            config.setStatus(1);
        }
        if (config.getIsDefault() == null) {
            config.setIsDefault(0);
        }
        if (!StringUtils.hasText(config.getConfigCategory())) {
            config.setConfigCategory("ANALYSIS");
        }
        if (!StringUtils.hasText(config.getSelectionStrategy())) {
            config.setSelectionStrategy("DEFAULT_FIRST");
        }
        // 如果设置为默认，取消同类别下其他默认配置
        if (Integer.valueOf(1).equals(config.getIsDefault())) {
            clearDefaultAiConfigByCategory(config.getConfigCategory());
        }
        aiConfigMapper.insert(config);
        return ResultUtil.success(config);
    }

    /**
     * 更新AI配置
     */
    @Transactional
    public Result<AiConfig> updateAiConfig(AiConfigDTO dto) {
        if (dto.getId() == null) {
            return ResultUtil.error("配置ID不能为空");
        }
        AiConfig existing = aiConfigMapper.selectById(dto.getId());
        if (existing == null) {
            return ResultUtil.error("AI配置不存在");
        }
        BeanUtils.copyProperties(dto, existing, "id", "createTime");
        existing.setUpdateTime(LocalDateTime.now());
        if (!StringUtils.hasText(existing.getConfigCategory())) {
            existing.setConfigCategory("ANALYSIS");
        }
        if (!StringUtils.hasText(existing.getSelectionStrategy())) {
            existing.setSelectionStrategy("DEFAULT_FIRST");
        }
        // 如果设置为默认，取消同类别下其他默认配置
        if (Integer.valueOf(1).equals(existing.getIsDefault())) {
            clearDefaultAiConfigByCategory(existing.getConfigCategory());
        }
        aiConfigMapper.updateById(existing);
        return ResultUtil.success(existing);
    }

    /**
     * 删除AI配置
     */
    @Transactional
    public Result<Void> deleteAiConfig(Long id) {
        AiConfig config = aiConfigMapper.selectById(id);
        if (config == null) {
            return ResultUtil.error("AI配置不存在");
        }
        aiConfigMapper.deleteById(id);
        return ResultUtil.success(null);
    }

    /**
     * 测试AI配置连通性
     */
    public Result<Map<String, Object>> testAiConfig(Long id) {
        AiConfig config = aiConfigMapper.selectById(id);
        if (config == null) {
            return ResultUtil.error("AI配置不存在");
        }
        // 先清除旧缓存，确保使用最新配置创建模型
        modelRouterService.clearCache(id);
        try {
            // 通过ModelRouterService创建模型实例并发送测试消息
            long start = System.currentTimeMillis();
            dev.langchain4j.model.chat.ChatLanguageModel model = modelRouterService.getModel(id);
            model.generate("你好，请回复ok");
            long latency = System.currentTimeMillis() - start;

            Map<String, Object> result = new HashMap<>();
            result.put("latency", latency);
            result.put("modelInfo", config.getModel());
            result.put("provider", config.getProvider());
            result.put("supportsVision", config.getSupportsVision() != null && config.getSupportsVision() == 1);
            result.put("supportsStreaming", config.getSupportsStreaming() != null && config.getSupportsStreaming() == 1);
            return ResultUtil.success(result);
        } catch (Exception e) {
            log.error("AI配置测试失败, id={}", id, e);
            return ResultUtil.error("AI配置测试失败: " + e.getMessage());
        } finally {
            // 测试完成后清除缓存
            modelRouterService.clearCache(id);
        }
    }

    private void clearDefaultAiConfigByCategory(String category) {
        AiConfig update = new AiConfig();
        update.setIsDefault(0);
        LambdaQueryWrapper<AiConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiConfig::getIsDefault, 1).eq(AiConfig::getConfigCategory, category);
        aiConfigMapper.update(update, wrapper);
    }

    /**
     * 更新类别下所有配置的选择策略
     */
    @Transactional
    public Result<Void> updateCategoryStrategy(String category, String strategy) {
        if (!"RANDOM".equals(strategy) && !"DEFAULT_FIRST".equals(strategy)) {
            return ResultUtil.error("无效的策略类型");
        }
        AiConfig update = new AiConfig();
        update.setSelectionStrategy(strategy);
        update.setUpdateTime(LocalDateTime.now());
        LambdaQueryWrapper<AiConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiConfig::getConfigCategory, category);
        aiConfigMapper.update(update, wrapper);
        return ResultUtil.success(null);
    }

    // ==================== Skill管理 ====================

    /**
     * 获取Prompt列表
     */
    public Result<Page<AiSkill>> getSkillList(Integer pageNum, Integer pageSize, String keyword, String category) {
        Page<AiSkill> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AiSkill> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(AiSkill::getName, keyword)
                    .or()
                    .like(AiSkill::getDescription, keyword);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(AiSkill::getCategory, category);
        }
        wrapper.orderByDesc(AiSkill::getCreateTime);
        aiSkillMapper.selectPage(page, wrapper);
        return ResultUtil.success(page);
    }

    /**
     * 获取Prompt详情
     */
    public Result<AiSkill> getSkillDetail(Long id) {
        AiSkill skill = aiSkillMapper.selectById(id);
        if (skill == null) {
            return ResultUtil.error("Prompt不存在");
        }
        return ResultUtil.success(skill);
    }

    /**
     * 创建Prompt
     */
    @Transactional
    public Result<AiSkill> createSkill(SkillDTO dto) {
        AiSkill skill = new AiSkill();
        BeanUtils.copyProperties(dto, skill);
        skill.setCreateTime(LocalDateTime.now());
        skill.setUpdateTime(LocalDateTime.now());
        if (skill.getStatus() == null) {
            skill.setStatus(1);
        }
        if (skill.getIsDefault() == null) {
            skill.setIsDefault(0);
        }
        if (!StringUtils.hasText(skill.getCategory())) {
            skill.setCategory("ANALYSIS");
        }
        // 如果设置为默认，取消同类别下其他默认Prompt
        if (Integer.valueOf(1).equals(skill.getIsDefault())) {
            clearDefaultSkillByCategory(skill.getCategory());
        }
        aiSkillMapper.insert(skill);
        return ResultUtil.success(skill);
    }

    /**
     * 更新Prompt
     */
    @Transactional
    public Result<AiSkill> updateSkill(SkillDTO dto) {
        if (dto.getId() == null) {
            return ResultUtil.error("Prompt ID不能为空");
        }
        AiSkill existing = aiSkillMapper.selectById(dto.getId());
        if (existing == null) {
            return ResultUtil.error("Prompt不存在");
        }
        BeanUtils.copyProperties(dto, existing, "id", "createTime");
        existing.setUpdateTime(LocalDateTime.now());
        if (!StringUtils.hasText(existing.getCategory())) {
            existing.setCategory("ANALYSIS");
        }
        // 如果设置为默认，取消同类别下其他默认Prompt
        if (Integer.valueOf(1).equals(existing.getIsDefault())) {
            clearDefaultSkillByCategory(existing.getCategory());
        }
        aiSkillMapper.updateById(existing);
        return ResultUtil.success(existing);
    }

    /**
     * 删除Prompt
     */
    @Transactional
    public Result<Void> deleteSkill(Long id) {
        AiSkill skill = aiSkillMapper.selectById(id);
        if (skill == null) {
            return ResultUtil.error("Prompt不存在");
        }
        aiSkillMapper.deleteById(id);
        return ResultUtil.success(null);
    }

    private void clearDefaultSkillByCategory(String category) {
        AiSkill update = new AiSkill();
        update.setIsDefault(0);
        LambdaQueryWrapper<AiSkill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiSkill::getIsDefault, 1).eq(AiSkill::getCategory, category);
        aiSkillMapper.update(update, wrapper);
    }

    // ==================== Minio配置 ====================

    /**
     * 获取Minio配置
     */
    public Result<MinioConfig> getMinioConfig() {
        LambdaQueryWrapper<MinioConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MinioConfig::getStatus, 1);
        wrapper.last("LIMIT 1");
        MinioConfig config = minioConfigMapper.selectOne(wrapper);
        if (config == null) {
            // 如果没有启用的配置，返回最新一条
            wrapper = new LambdaQueryWrapper<>();
            wrapper.orderByDesc(MinioConfig::getCreateTime);
            wrapper.last("LIMIT 1");
            config = minioConfigMapper.selectOne(wrapper);
        }
        return ResultUtil.success(config);
    }

    /**
     * 更新Minio配置
     */
    @Transactional
    public Result<MinioConfig> updateMinioConfig(MinioConfigDTO dto) {
        MinioConfig config;
        if (dto.getId() != null) {
            config = minioConfigMapper.selectById(dto.getId());
            if (config == null) {
                return ResultUtil.error("Minio配置不存在");
            }
            BeanUtils.copyProperties(dto, config, "createTime");
        } else {
            config = new MinioConfig();
            BeanUtils.copyProperties(dto, config);
            config.setCreateTime(LocalDateTime.now());
        }
        config.setUpdateTime(LocalDateTime.now());
        if (config.getStatus() == null) {
            config.setStatus(1);
        }
        if (dto.getId() != null) {
            minioConfigMapper.updateById(config);
        } else {
            minioConfigMapper.insert(config);
        }
        return ResultUtil.success(config);
    }

    /**
     * 测试Minio配置连通性
     */
    public Result<Map<String, Object>> testMinioConfig(MinioConfigDTO dto) {
        Map<String, Object> result = new HashMap<>();
        try {
            MinioClient testClient = MinioClient.builder()
                    .endpoint(dto.getEndpoint())
                    .credentials(dto.getAccessKey(), dto.getSecretKey())
                    .region(dto.getRegion())
                    .build();

            // 尝试列出存储桶来验证连通性
            boolean bucketExists = testClient.bucketExists(
                    BucketExistsArgs.builder().bucket(dto.getBucketName()).build()
            );

            result.put("endpoint", dto.getEndpoint());
            result.put("bucketName", dto.getBucketName());
            result.put("bucketExists", bucketExists);
            result.put("status", "success");
            result.put("message", bucketExists ? "连接成功，存储桶已存在" : "连接成功，存储桶不存在，请先创建");
            return ResultUtil.success(result);
        } catch (Exception e) {
            log.error("Minio配置测试失败", e);
            result.put("status", "failed");
            result.put("message", "连接失败: " + e.getMessage());
            return ResultUtil.error("Minio连接测试失败: " + e.getMessage());
        }
    }

    // ==================== 用户管理 ====================

    /**
     * 获取用户列表
     */
    public Result<Page<SysUser>> getUserList(Integer pageNum, Integer pageSize, String keyword, String role, Integer status) {
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or()
                    .like(SysUser::getRealName, keyword)
                    .or()
                    .like(SysUser::getPhone, keyword)
                    .or()
                    .like(SysUser::getEmail, keyword));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(SysUser::getRole, role);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getCreateTime);
        sysUserMapper.selectPage(page, wrapper);
        // 脱敏处理：清除密码字段
        page.getRecords().forEach(user -> user.setPassword(null));
        return ResultUtil.success(page);
    }

    /**
     * 更新用户状态
     */
    @Transactional
    public Result<Void> updateUserStatus(Long userId, Integer status) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ResultUtil.error("用户不存在");
        }
        user.setStatus(status);
        user.setUpdateTime(LocalDateTime.now());
        sysUserMapper.updateById(user);
        return ResultUtil.success(null);
    }

    /**
     * 重置用户密码
     */
    @Transactional
    public Result<String> resetUserPassword(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ResultUtil.error("用户不存在");
        }
        String newPassword = generateRandomPassword();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdateTime(LocalDateTime.now());
        sysUserMapper.updateById(user);
        return ResultUtil.success(newPassword);
    }

    /**
     * 删除用户
     */
    @Transactional
    public Result<Void> deleteUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ResultUtil.error("用户不存在");
        }
        if ("ADMIN".equals(user.getRole())) {
            return ResultUtil.error("不能删除管理员账号");
        }
        sysUserMapper.deleteById(userId);
        return ResultUtil.success(null);
    }

    private String generateRandomPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 10; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    // ==================== 系统配置 ====================

    /**
     * 获取所有系统配置
     */
    public Result<List<SystemConfig>> getSystemConfigList() {
        List<SystemConfig> list = systemConfigMapper.selectList(new LambdaQueryWrapper<>());
        return ResultUtil.success(list);
    }

    /**
     * 获取单个系统配置值
     */
    public String getSystemConfigValue(String key) {
        SystemConfig config = systemConfigMapper.selectOne(
                new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, key));
        return config != null ? config.getConfigValue() : null;
    }

    /**
     * 更新系统配置
     */
    @Transactional
    public Result<Void> updateSystemConfig(Map<String, String> configs) {
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            SystemConfig existing = systemConfigMapper.selectOne(
                    new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, entry.getKey()));
            if (existing != null) {
                existing.setConfigValue(entry.getValue());
                existing.setUpdateTime(LocalDateTime.now());
                systemConfigMapper.updateById(existing);
            } else {
                SystemConfig newConfig = new SystemConfig();
                newConfig.setConfigKey(entry.getKey());
                newConfig.setConfigValue(entry.getValue());
                newConfig.setCreateTime(LocalDateTime.now());
                newConfig.setUpdateTime(LocalDateTime.now());
                systemConfigMapper.insert(newConfig);
            }
        }
        return ResultUtil.success(null);
    }

    // ==================== 统计数据 ====================

    /**
     * 获取概览统计数据
     */
    public Result<Map<String, Object>> getOverviewStats() {
        Map<String, Object> stats = new HashMap<>();

        // 总用户数
        long totalUsers = sysUserMapper.selectCount(new LambdaQueryWrapper<>());
        stats.put("totalUsers", totalUsers);

        // 今日新增用户
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        long todayNewUsers = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().ge(SysUser::getCreateTime, todayStart));
        stats.put("todayNewUsers", todayNewUsers);

        // 总分析任务数
        long totalTasks = analysisTaskMapper.selectCount(new LambdaQueryWrapper<>());
        stats.put("totalTasks", totalTasks);

        // 今日新增任务
        long todayNewTasks = analysisTaskMapper.selectCount(
                new LambdaQueryWrapper<AnalysisTask>().ge(AnalysisTask::getCreateTime, todayStart));
        stats.put("todayNewTasks", todayNewTasks);

        // 完成任务数
        long completedTasks = analysisTaskMapper.selectCount(
                new LambdaQueryWrapper<AnalysisTask>().eq(AnalysisTask::getStatus, "COMPLETED"));
        stats.put("completedTasks", completedTasks);

        // 运行中任务数
        long runningTasks = analysisTaskMapper.selectCount(
                new LambdaQueryWrapper<AnalysisTask>().eq(AnalysisTask::getStatus, "RUNNING"));
        stats.put("runningTasks", runningTasks);

        // 失败任务数
        long failedTasks = analysisTaskMapper.selectCount(
                new LambdaQueryWrapper<AnalysisTask>().eq(AnalysisTask::getStatus, "FAILED"));
        stats.put("failedTasks", failedTasks);

        // AI配置数
        long aiConfigCount = aiConfigMapper.selectCount(new LambdaQueryWrapper<>());
        stats.put("aiConfigCount", aiConfigCount);

        // 技能数
        long skillCount = aiSkillMapper.selectCount(new LambdaQueryWrapper<>());
        stats.put("skillCount", skillCount);

        return ResultUtil.success(stats);
    }

    /**
     * 获取分析趋势数据（最近30天每天的任务数）
     */
    public Result<List<Map<String, Object>>> getAnalysisTrend(Integer days) {
        if (days == null || days <= 0) {
            days = 30;
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime dayEnd = LocalDateTime.of(date, LocalTime.MAX);

            long count = analysisTaskMapper.selectCount(
                    new LambdaQueryWrapper<AnalysisTask>()
                            .ge(AnalysisTask::getCreateTime, dayStart)
                            .le(AnalysisTask::getCreateTime, dayEnd));

            Map<String, Object> item = new HashMap<>();
            item.put("date", date.format(formatter));
            item.put("count", count);
            trend.add(item);
        }
        return ResultUtil.success(trend);
    }

    /**
     * 获取学科分布统计
     */
    public Result<List<Map<String, Object>>> getSubjectDistribution() {
        List<AnalysisTask> tasks = analysisTaskMapper.selectList(
                new LambdaQueryWrapper<AnalysisTask>()
                        .select(AnalysisTask::getSubject)
                        .isNotNull(AnalysisTask::getSubject));

        Map<String, Long> distribution = tasks.stream()
                .filter(t -> StringUtils.hasText(t.getSubject()))
                .collect(Collectors.groupingBy(AnalysisTask::getSubject, Collectors.counting()));

        List<Map<String, Object>> result = distribution.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("subject", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                })
                .sorted((a, b) -> Long.compare((Long) b.get("count"), (Long) a.get("count")))
                .collect(Collectors.toList());

        return ResultUtil.success(result);
    }

    /**
     * 获取常见问题统计（失败任务原因分析）
     */
    public Result<List<Map<String, Object>>> getCommonIssues() {
        List<AnalysisTask> failedTasks = analysisTaskMapper.selectList(
                new LambdaQueryWrapper<AnalysisTask>()
                        .eq(AnalysisTask::getStatus, "FAILED")
                        .isNotNull(AnalysisTask::getErrorMessage)
                        .select(AnalysisTask::getErrorMessage));

        Map<String, Long> issueMap = failedTasks.stream()
                .filter(t -> StringUtils.hasText(t.getErrorMessage()))
                .collect(Collectors.groupingBy(AnalysisTask::getErrorMessage, Collectors.counting()));

        List<Map<String, Object>> result = issueMap.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("issue", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                })
                .sorted((a, b) -> Long.compare((Long) b.get("count"), (Long) a.get("count")))
                .limit(10)
                .collect(Collectors.toList());

        return ResultUtil.success(result);
    }
}
