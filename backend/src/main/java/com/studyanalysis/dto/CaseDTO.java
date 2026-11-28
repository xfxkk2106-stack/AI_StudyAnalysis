package com.studyanalysis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 教学案例提交DTO
 */
@Data
public class CaseDTO {

    /** 语义文本（题目+学生答案+错因） */
    @NotBlank(message = "语义文本不能为空")
    private String document;

    /** 学科 */
    @NotBlank(message = "学科不能为空")
    private String subject;

    /** 知识点数组 */
    @NotEmpty(message = "知识点不能为空")
    private List<String> topics;

    /** 题型 */
    @NotBlank(message = "题型不能为空")
    private String questionType;

    /** 难度：easy/medium/hard */
    @NotBlank(message = "难度不能为空")
    private String difficulty;

    /** 错因标签 */
    private List<String> possibleErrors;
}
