package com.studyanalysis.controller;

import com.studyanalysis.entity.AnalysisTask;
import com.studyanalysis.mapper.AnalysisTaskMapper;
import com.studyanalysis.utils.ResultUtil;
import com.studyanalysis.config.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 导出控制器
 * 提供分析结果导出为PDF、Excel、Word等格式的接口
 */
@Slf4j
@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class ExportController {

    private final AnalysisTaskMapper analysisTaskMapper;

    /**
     * 导出分析结果为PDF
     *
     * @param taskId 任务ID
     * @return 导出结果（包含下载URL或Base64内容）
     */
    @GetMapping("/pdf/{taskId}")
    public Result<Map<String, Object>> exportPdf(@PathVariable String taskId) {
        AnalysisTask task = getCompletedTask(taskId);

        // TODO: 实现PDF导出逻辑
        // 1. 使用iText或Flying Saucer将分析结果转换为PDF
        // 2. 上传PDF到MinIO
        // 3. 返回下载URL
        Map<String, Object> result = new HashMap<>();
        result.put("taskId", task.getTaskId());
        result.put("format", "PDF");
        result.put("title", task.getTitle());
        result.put("result", task.getResult());
        result.put("downloadUrl", null); // TODO: 填入实际下载URL

        log.info("PDF导出请求，taskId: {}", taskId);
        return ResultUtil.success(result);
    }

    /**
     * 导出分析结果为Excel
     *
     * @param taskId 任务ID
     * @return 导出结果（包含下载URL）
     */
    @GetMapping("/excel/{taskId}")
    public Result<Map<String, Object>> exportExcel(@PathVariable String taskId) {
        AnalysisTask task = getCompletedTask(taskId);

        // TODO: 实现Excel导出逻辑
        // 1. 使用Apache POI将分析结果转换为Excel
        // 2. 上传Excel到MinIO
        // 3. 返回下载URL
        Map<String, Object> result = new HashMap<>();
        result.put("taskId", task.getTaskId());
        result.put("format", "EXCEL");
        result.put("title", task.getTitle());
        result.put("result", task.getResult());
        result.put("downloadUrl", null); // TODO: 填入实际下载URL

        log.info("Excel导出请求，taskId: {}", taskId);
        return ResultUtil.success(result);
    }

    /**
     * 导出分析结果为Word
     *
     * @param taskId 任务ID
     * @return 导出结果（包含下载URL）
     */
    @GetMapping("/word/{taskId}")
    public Result<Map<String, Object>> exportWord(@PathVariable String taskId) {
        AnalysisTask task = getCompletedTask(taskId);

        // TODO: 实现Word导出逻辑
        // 1. 使用Apache POI将分析结果转换为Word
        // 2. 上传Word到MinIO
        // 3. 返回下载URL
        Map<String, Object> result = new HashMap<>();
        result.put("taskId", task.getTaskId());
        result.put("format", "WORD");
        result.put("title", task.getTitle());
        result.put("result", task.getResult());
        result.put("downloadUrl", null); // TODO: 填入实际下载URL

        log.info("Word导出请求，taskId: {}", taskId);
        return ResultUtil.success(result);
    }

    /**
     * 获取已完成的分析任务
     *
     * @param taskId 任务ID
     * @return 分析任务
     */
    private AnalysisTask getCompletedTask(String taskId) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AnalysisTask> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(AnalysisTask::getTaskId, taskId);
        AnalysisTask task = analysisTaskMapper.selectOne(wrapper);

        if (task == null) {
            throw new RuntimeException("分析任务不存在，taskId: " + taskId);
        }
        if (!"COMPLETED".equals(task.getStatus())) {
            throw new RuntimeException("分析任务尚未完成，无法导出，当前状态: " + task.getStatus());
        }
        return task;
    }
}
