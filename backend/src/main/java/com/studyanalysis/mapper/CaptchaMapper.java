package com.studyanalysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.studyanalysis.entity.Captcha;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CaptchaMapper extends BaseMapper<Captcha> {
}
