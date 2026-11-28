package com.studyanalysis.controller;

import com.studyanalysis.config.Result;
import com.studyanalysis.dto.CaptchaDTO;
import com.studyanalysis.dto.LoginDTO;
import com.studyanalysis.dto.RegisterDTO;
import com.studyanalysis.service.AuthService;
import com.studyanalysis.utils.ResultUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 获取验证码
     */
    @GetMapping("/captcha")
    public Result<CaptchaDTO> getCaptcha() {
        CaptchaDTO captcha = authService.getCaptcha();
        return ResultUtil.success(captcha);
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return ResultUtil.success();
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<Map<String, String>> login(@Valid @RequestBody LoginDTO dto) {
        Map<String, String> tokens = authService.login(dto);
        return ResultUtil.success(tokens);
    }

    /**
     * 刷新Token
     */
    @PostMapping("/refresh")
    public Result<Map<String, String>> refresh(@RequestBody Map<String, String> requestBody) {
        String refreshToken = requestBody.get("refreshToken");
        if (refreshToken == null || refreshToken.isEmpty()) {
            return ResultUtil.error("Refresh Token不能为空");
        }
        Map<String, String> tokens = authService.refreshToken(refreshToken);
        return ResultUtil.success(tokens);
    }

    /**
     * 用户登出
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String token) {
        authService.logout(token);
        return ResultUtil.success();
    }
}
