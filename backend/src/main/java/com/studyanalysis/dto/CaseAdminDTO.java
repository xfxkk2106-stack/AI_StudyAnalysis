package com.studyanalysis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class CaseAdminDTO {

    @NotBlank(message = "语义文本不能为空")
    private String document;

    @NotBlank(message = "学科不能为空")
    private String subject;

    @NotEmpty(message = "知识点不能为空")
    private List<String> topics;

    @NotBlank(message = "题型不能为空")
    private String questionType;

    @NotBlank(message = "难度不能为空")
    private String difficulty;

    private List<String> possibleErrors;

    private String source;
}
