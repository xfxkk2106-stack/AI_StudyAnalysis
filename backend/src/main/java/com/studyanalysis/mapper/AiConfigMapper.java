package com.studyanalysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.studyanalysis.entity.AiConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AiConfigMapper extends BaseMapper<AiConfig> {

    /**
     * 从指定类别中随机选一条启用的配置
     */
    @Select("SELECT * FROM ai_config WHERE config_category = #{category} AND status = 1 ORDER BY RAND() LIMIT 1")
    AiConfig selectRandomByCategory(@Param("category") String category);
}
