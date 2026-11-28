package com.studyanalysis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 验证码实体
 */
@Data
@TableName("captcha")
public class Captcha {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 验证码内容 */
    private String code;

    /** 过期时间 */
    private LocalDateTime expireTime;

    /** 是否已使用：0-未使用，1-已使用 */
    private Integer used;

    /** 创建时间 */
    private LocalDateTime createTime;
}
