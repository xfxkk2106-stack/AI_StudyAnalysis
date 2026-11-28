package com.studyanalysis.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyanalysis.entity.SysUser;
import com.studyanalysis.mapper.SysUserMapper;
import com.studyanalysis.utils.JwtUtil;
import com.studyanalysis.config.Result;
import com.studyanalysis.utils.ResultUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public Result<?> getUserInfo(@RequestHeader("Authorization") String authorization) {
        Long userId = getUserIdFromToken(authorization);
        if (userId == null) {
            return ResultUtil.error("未登录或Token已过期");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ResultUtil.error("用户不存在");
        }

        // 脱敏处理
        user.setPassword(null);

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("realName", user.getRealName());
        userInfo.put("phone", user.getPhone());
        userInfo.put("email", user.getEmail());
        userInfo.put("role", user.getRole());
        userInfo.put("status", user.getStatus());
        userInfo.put("lastLoginTime", user.getLastLoginTime());
        userInfo.put("createTime", user.getCreateTime());

        return ResultUtil.success(userInfo);
    }

    /**
     * 更新当前用户信息
     */
    @PutMapping("/info")
    public Result<?> updateUserInfo(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody UpdateUserDTO dto) {
        Long userId = getUserIdFromToken(authorization);
        if (userId == null) {
            return ResultUtil.error("未登录或Token已过期");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ResultUtil.error("用户不存在");
        }

        // 检查手机号是否已被其他用户使用
        if (dto.getPhone() != null && !dto.getPhone().equals(user.getPhone())) {
            LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUser::getPhone, dto.getPhone())
                    .ne(SysUser::getId, userId);
            if (sysUserMapper.selectCount(wrapper) > 0) {
                return ResultUtil.error("该手机号已被其他用户使用");
            }
            user.setPhone(dto.getPhone());
        }

        // 检查邮箱是否已被其他用户使用
        if (dto.getEmail() != null && !dto.getEmail().equals(user.getEmail())) {
            LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUser::getEmail, dto.getEmail())
                    .ne(SysUser::getId, userId);
            if (sysUserMapper.selectCount(wrapper) > 0) {
                return ResultUtil.error("该邮箱已被其他用户使用");
            }
            user.setEmail(dto.getEmail());
        }

        if (dto.getRealName() != null) {
            user.setRealName(dto.getRealName());
        }

        user.setUpdateTime(LocalDateTime.now());
        sysUserMapper.updateById(user);

        return ResultUtil.success(null);
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    public Result<?> updatePassword(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody UpdatePasswordDTO dto) {
        Long userId = getUserIdFromToken(authorization);
        if (userId == null) {
            return ResultUtil.error("未登录或Token已过期");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ResultUtil.error("用户不存在");
        }

        // 验证旧密码
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            return ResultUtil.error("旧密码不正确");
        }

        // 验证新密码一致性
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            return ResultUtil.error("两次输入的新密码不一致");
        }

        // 验证新密码不能与旧密码相同
        if (passwordEncoder.matches(dto.getNewPassword(), user.getPassword())) {
            return ResultUtil.error("新密码不能与旧密码相同");
        }

        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        user.setUpdateTime(LocalDateTime.now());
        sysUserMapper.updateById(user);

        return ResultUtil.success(null);
    }

    /**
     * 从Token中解析用户ID
     */
    private Long getUserIdFromToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        String token = authorization.substring(7);
        try {
            return jwtUtil.getUserIdFromToken(token);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 更新用户信息DTO
     */
    @Data
    public static class UpdateUserDTO {
        private String realName;
        private String phone;
        private String email;
    }

    /**
     * 修改密码DTO
     */
    @Data
    public static class UpdatePasswordDTO {
        @NotBlank(message = "旧密码不能为空")
        private String oldPassword;

        @NotBlank(message = "新密码不能为空")
        private String newPassword;

        @NotBlank(message = "确认密码不能为空")
        private String confirmPassword;
    }
}
