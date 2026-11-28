package com.studyanalysis.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "question_case", autoResultMap = true)
public class QuestionCase {

    @TableId
    private String id;

    private String document;

    private String subject;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> topics;

    private String questionType;

    private String difficulty;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> possibleErrors;

    private String source;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
