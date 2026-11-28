package com.studyanalysis.dto;

import lombok.Data;

/**
 * 验证码响应DTO
 */
@Data
public class CaptchaDTO {

    /** 验证码ID */
    private String captchaId;

    /** 验证码图片（Base64编码） */
    private String captchaImage;

    public CaptchaDTO() {
    }

    public CaptchaDTO(String captchaId, String captchaImage) {
        this.captchaId = captchaId;
        this.captchaImage = captchaImage;
    }
}
