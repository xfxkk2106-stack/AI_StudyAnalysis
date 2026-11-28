package com.studyanalysis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI Prompt（提示词模板）实体
 */
@Data
@TableName("ai_skill")
public class AiSkill {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 技能名称 */
    private String name;

    /** 技能描述 */
    private String description;

    /** 技能内容（提示词模板） */
    private String content;

    /** 分类 */
    private String category;

    /** 状态：0-禁用，1-启用 */
    private Integer status;

    /** 是否默认技能：0-否，1-是 */
    private Integer isDefault;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
