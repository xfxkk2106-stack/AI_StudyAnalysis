package com.studyanalysis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Token黑名单实体（用于注销/失效Token管理）
 */
@Data
@TableName("token_blacklist")
public class TokenBlacklist {

    /** 主键ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** Token字符串 */
    private String token;

    /** 过期时间 */
    private LocalDateTime expireTime;

    /** 创建时间 */
    private LocalDateTime createTime;
}
