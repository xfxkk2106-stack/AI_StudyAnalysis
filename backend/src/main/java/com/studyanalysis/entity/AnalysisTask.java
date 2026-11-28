package com.studyanalysis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分析任务实体
 */
@Data
@TableName("analysis_task")
public class AnalysisTask {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务编号（唯一标识） */
    private String taskId;

    /** 用户ID */
    private Long userId;

    /** 任务标题 */
    private String title;

    /** 学科 */
    private String subject;

    /** 年级 */
    private String grade;

    /** 使用的技能ID */
    private Long skillId;

    /** 使用的AI配置ID */
    private Long aiConfigId;

    /** 文件URL列表（JSON格式） */
    private String fileUrls;

    /** 任务描述 */
    private String description;

    /** 分析类型 */
    private String analysisType;

    /** 状态：PENDING-待处理，RUNNING-运行中，COMPLETED-已完成，FAILED-失败 */
    private String status;

    /** 进度百分比（0-100） */
    private Integer progress;

    /** 当前执行步骤 */
    private String currentStep;

    /** 分析结果 */
    private String result;

    /** 错误信息 */
    private String errorMessage;

    /** 输入Token数 */
    private Long inputTokens;

    /** 输出Token数 */
    private Long outputTokens;

    /** 总Token数 */
    private Long totalTokens;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 开始执行时间 */
    private LocalDateTime startTime;

    /** 完成时间 */
    private LocalDateTime completeTime;
}
