package com.studyanalysis.controller;

import com.studyanalysis.service.AnalysisService;
import com.studyanalysis.utils.JwtUtil;
import com.studyanalysis.utils.ResultUtil;
import com.studyanalysis.config.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 分析控制器
 * 提供文件上传、分析任务管理等接口
 */
@RestController
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;
    private final JwtUtil jwtUtil;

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
     * @param authorization Authorization请求头
     * @return 任务ID
     */
    @PostMapping("/upload")
    public Result<Map<String, Object>> uploadAndAnalyze(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("title") String title,
            @RequestParam(value = "subject", required = false) String subject,
            @RequestParam(value = "grade", required = false) String grade,
            @RequestParam(value = "skillId", required = false) Long skillId,
            @RequestParam(value = "aiConfigId", required = false) Long aiConfigId,
            @RequestParam(value = "analysisType", required = false, defaultValue = "EXAM") String analysisType,
            @RequestParam(value = "description", required = false) String description,
            @RequestHeader("Authorization") String authorization) {

        Long userId = getUserIdFromToken(authorization);
        Map<String, Object> result = analysisService.uploadAndAnalyze(
                files, title, subject, grade, skillId, aiConfigId, analysisType, description, userId);
        return ResultUtil.success("分析任务创建成功", result);
    }

    /**
     * 获取分析任务状态
     *
     * @param taskId 任务ID
     * @return 任务状态信息
     */
    @GetMapping("/status/{taskId}")
    public Result<Map<String, Object>> getAnalysisStatus(@PathVariable String taskId) {
        Map<String, Object> status = analysisService.getAnalysisStatus(taskId);
        return ResultUtil.success(status);
    }

    /**
     * 获取分析结果
     *
     * @param taskId 任务ID
     * @return 分析结果
     */
    @GetMapping("/result/{taskId}")
    public Result<Map<String, Object>> getAnalysisResult(@PathVariable String taskId) {
        Map<String, Object> result = analysisService.getAnalysisResult(taskId);
        return ResultUtil.success(result);
    }

    /**
     * 获取分析任务列表
     *
     * @param page         页码（默认1）
     * @param size         每页大小（默认10）
     * @param subject      学科筛选
     * @param grade        年级筛选
     * @param status       状态筛选
     * @param analysisType 分析类型筛选
     * @param keyword      关键词搜索
     * @param authorization Authorization请求头
     * @return 分页结果
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> getAnalysisList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "subject", required = false) String subject,
            @RequestParam(value = "grade", required = false) String grade,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "analysisType", required = false) String analysisType,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestHeader("Authorization") String authorization) {

        Long userId = getUserIdFromToken(authorization);
        Map<String, Object> result = analysisService.getAnalysisList(
                userId, page, size, subject, grade, status, analysisType, keyword);
        return ResultUtil.success(result);
    }

    /**
     * 删除分析任务
     *
     * @param taskId 任务ID
     * @return 操作结果
     */
    @DeleteMapping("/{taskId}")
    public Result<Void> deleteAnalysis(@PathVariable String taskId) {
        analysisService.deleteAnalysis(taskId);
        return ResultUtil.success("删除成功", null);
    }

    /**
     * 重试失败的分析任务
     *
     * @param taskId 任务ID
     * @return 操作结果
     */
    @PostMapping("/{taskId}/retry")
    public Result<Void> retryAnalysis(@PathVariable String taskId) {
        analysisService.retryAnalysis(taskId);
        return ResultUtil.success("重试任务已提交", null);
    }

    /**
     * 从JWT Token中提取用户ID
     *
     * @param authorization Authorization请求头
     * @return 用户ID
     */
    private Long getUserIdFromToken(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            Map<String, Object> claims = jwtUtil.parseToken(token);
            Object userId = claims.get("userId");
            if (userId instanceof Integer) {
                return ((Integer) userId).longValue();
            }
            return (Long) userId;
        }
        throw new RuntimeException("未获取到用户信息");
    }
}
