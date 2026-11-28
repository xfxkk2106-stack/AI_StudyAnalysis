package com.studyanalysis.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Prompt（提示词模板）请求DTO
 */
@Data
public class SkillDTO {

    /** 主键ID（更新时必填） */
    private Long id;

    /** Prompt名称 */
    @NotBlank(message = "Prompt名称不能为空")
    private String name;

    /** Prompt描述 */
    private String description;

    /** Prompt内容（提示词模板） */
    @NotBlank(message = "Prompt内容不能为空")
    private String content;

    /** 分类 */
    private String category;

    /** 状态：0-禁用，1-启用 */
    @JsonDeserialize(using = BooleanToIntegerDeserializer.class)
    private Integer status;

    /** 是否默认技能：0-否，1-是 */
    @JsonDeserialize(using = BooleanToIntegerDeserializer.class)
    private Integer isDefault;
}
