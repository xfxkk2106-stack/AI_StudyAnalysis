package com.studyanalysis.controller;

import com.studyanalysis.dto.AiConfigDTO;
import com.studyanalysis.dto.MinioConfigDTO;
import com.studyanalysis.dto.SkillDTO;
import com.studyanalysis.service.AdminService;
import com.studyanalysis.config.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理员控制器
 */
@RestController
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // ==================== AI配置管理 ====================

    /**
     * 获取AI配置列表
     */
    @GetMapping("/api/admin/ai-config")
    public Result<?> getAiConfigList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        return adminService.getAiConfigList(pageNum, pageSize, keyword, category);
    }

    /**
     * 更新类别选择策略
     */
    @PutMapping("/api/admin/ai-config/strategy/{category}")
    public Result<?> updateCategoryStrategy(
            @PathVariable String category,
            @RequestParam String strategy) {
        return adminService.updateCategoryStrategy(category, strategy);
    }

    /**
     * 创建AI配置
     */
    @PostMapping("/api/admin/ai-config")
    public Result<?> createAiConfig(@Valid @RequestBody AiConfigDTO dto) {
        return adminService.createAiConfig(dto);
    }

    /**
     * 更新AI配置
     */
    @PutMapping("/api/admin/ai-config/{id}")
    public Result<?> updateAiConfig(@PathVariable Long id, @Valid @RequestBody AiConfigDTO dto) {
        dto.setId(id);
        return adminService.updateAiConfig(dto);
    }

    /**
     * 删除AI配置
     */
    @DeleteMapping("/api/admin/ai-config/{id}")
    public Result<?> deleteAiConfig(@PathVariable Long id) {
        return adminService.deleteAiConfig(id);
    }

    /**
     * 测试AI配置
     */
    @PostMapping("/api/admin/ai-config/{id}/test")
    public Result<?> testAiConfig(@PathVariable Long id) {
        return adminService.testAiConfig(id);
    }

    // ==================== Prompt管理 ====================

    /**
     * 获取Prompt列表
     */
    @GetMapping("/api/admin/skill")
    public Result<?> getSkillList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        return adminService.getSkillList(pageNum, pageSize, keyword, category);
    }

    /**
     * 获取Prompt详情
     */
    @GetMapping("/api/admin/skill/{id}")
    public Result<?> getSkillDetail(@PathVariable Long id) {
        return adminService.getSkillDetail(id);
    }

    /**
     * 创建Prompt
     */
    @PostMapping("/api/admin/skill")
    public Result<?> createSkill(@Valid @RequestBody SkillDTO dto) {
        return adminService.createSkill(dto);
    }

    /**
     * 更新Prompt
     */
    @PutMapping("/api/admin/skill/{id}")
    public Result<?> updateSkill(@PathVariable Long id, @Valid @RequestBody SkillDTO dto) {
        dto.setId(id);
        return adminService.updateSkill(dto);
    }

    /**
     * 删除Prompt
     */
    @DeleteMapping("/api/admin/skill/{id}")
    public Result<?> deleteSkill(@PathVariable Long id) {
        return adminService.deleteSkill(id);
    }

    // ==================== Minio配置 ====================

    /**
     * 获取Minio配置
     */
    @GetMapping("/api/admin/minio-config")
    public Result<?> getMinioConfig() {
        return adminService.getMinioConfig();
    }

    /**
     * 更新Minio配置
     */
    @PutMapping("/api/admin/minio-config")
    public Result<?> updateMinioConfig(@Valid @RequestBody MinioConfigDTO dto) {
        return adminService.updateMinioConfig(dto);
    }

    /**
     * 测试Minio配置
     */
    @PostMapping("/api/admin/minio-config/test")
    public Result<?> testMinioConfig(@Valid @RequestBody MinioConfigDTO dto) {
        return adminService.testMinioConfig(dto);
    }

    // ==================== 用户管理 ====================

    /**
     * 获取用户列表
     */
    @GetMapping("/api/admin/user/list")
    public Result<?> getUserList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {
        return adminService.getUserList(pageNum, pageSize, keyword, role, status);
    }

    /**
     * 更新用户状态
     */
    @PutMapping("/api/admin/user/{userId}/status")
    public Result<?> updateUserStatus(
            @PathVariable Long userId,
            @RequestParam Integer status) {
        return adminService.updateUserStatus(userId, status);
    }

    /**
     * 重置用户密码
     */
    @PostMapping("/api/admin/user/{userId}/reset-password")
    public Result<?> resetUserPassword(@PathVariable Long userId) {
        return adminService.resetUserPassword(userId);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/api/admin/user/{userId}")
    public Result<?> deleteUser(@PathVariable Long userId) {
        return adminService.deleteUser(userId);
    }

    // ==================== 系统配置 ====================

    /**
     * 获取系统配置列表
     */
    @GetMapping("/api/admin/system-config")
    public Result<?> getSystemConfig() {
        return adminService.getSystemConfigList();
    }

    /**
     * 更新系统配置
     */
    @PutMapping("/api/admin/system-config")
    public Result<?> updateSystemConfig(@RequestBody Map<String, String> configs) {
        return adminService.updateSystemConfig(configs);
    }

    // ==================== 统计数据 ====================

    /**
     * 获取概览统计数据
     */
    @GetMapping("/api/statistics/overview")
    public Result<?> getOverviewStats() {
        return adminService.getOverviewStats();
    }

    /**
     * 获取分析趋势
     */
    @GetMapping("/api/statistics/trend")
    public Result<?> getAnalysisTrend(@RequestParam(required = false) Integer days) {
        return adminService.getAnalysisTrend(days);
    }

    /**
     * 获取学科分布
     */
    @GetMapping("/api/statistics/subject-distribution")
    public Result<?> getSubjectDistribution() {
        return adminService.getSubjectDistribution();
    }

    /**
     * 获取常见问题
     */
    @GetMapping("/api/statistics/common-issues")
    public Result<?> getCommonIssues() {
        return adminService.getCommonIssues();
    }
}
