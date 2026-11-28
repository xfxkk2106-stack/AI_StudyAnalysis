package com.studyanalysis.service;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyanalysis.dto.CaptchaDTO;
import com.studyanalysis.dto.LoginDTO;
import com.studyanalysis.dto.RegisterDTO;
import com.studyanalysis.entity.SysUser;
import com.studyanalysis.entity.TokenBlacklist;
import com.studyanalysis.mapper.SysUserMapper;
import com.studyanalysis.mapper.TokenBlacklistMapper;
import com.studyanalysis.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final StringRedisTemplate redisTemplate;
    private final SysUserMapper sysUserMapper;
    private final TokenBlacklistMapper tokenBlacklistMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    /** 验证码Redis前缀 */
    private static final String CAPTCHA_PREFIX = "captcha:";

    /** Token黑名单Redis前缀 */
    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";

    /** 验证码过期时间（分钟） */
    private static final long CAPTCHA_EXPIRE_MINUTES = 5;

    /**
     * 获取验证码
     *
     * @return 验证码DTO，包含验证码ID和Base64图片
     */
    public CaptchaDTO getCaptcha() {
        // 使用Hutool生成验证码
        LineCaptcha lineCaptcha = CaptchaUtil.createLineCaptcha(200, 80, 4, 60);
        String code = lineCaptcha.getCode();
        String captchaId = IdUtil.fastSimpleUUID();

        // 将验证码存入Redis，设置5分钟过期
        redisTemplate.opsForValue().set(
                CAPTCHA_PREFIX + captchaId,
                code,
                CAPTCHA_EXPIRE_MINUTES,
                TimeUnit.MINUTES
        );

        // 将验证码图片转为Base64
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        lineCaptcha.write(outputStream);
        String base64Image = Base64.getEncoder().encodeToString(outputStream.toByteArray());

        log.info("生成验证码成功，captchaId: {}", captchaId);
        return new CaptchaDTO(captchaId, base64Image);
    }

    /**
     * 用户注册
     *
     * @param dto 注册请求DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO dto) {
        // 验证两次密码是否一致
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new RuntimeException("两次输入的密码不一致");
        }

        // 验证验证码
        validateCaptcha(dto.getCaptchaId(), dto.getCaptchaCode());

        // 验证用户名是否已存在
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, dto.getUsername());
        Long count = sysUserMapper.selectCount(queryWrapper);
        if (count > 0) {
            throw new RuntimeException("用户名已存在");
        }

        // 创建用户
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setRole("USER");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());

        sysUserMapper.insert(user);
        log.info("用户注册成功，username: {}", dto.getUsername());
    }

    /**
     * 用户登录
     *
     * @param dto 登录请求DTO
     * @return Token信息
     */
    public Map<String, String> login(LoginDTO dto) {
        // 验证验证码
        validateCaptcha(dto.getCaptchaId(), dto.getCaptchaCode());

        // 查询用户
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, dto.getUsername());
        SysUser user = sysUserMapper.selectOne(queryWrapper);
        if (user == null) {
            throw new RuntimeException("用户名或密码错误");
        }

        // 验证密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }

        // 验证用户状态
        if (user.getStatus() == 0) {
            throw new RuntimeException("该账号已被禁用");
        }

        // 生成Token
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("role", user.getRole());

        String accessToken = jwtUtil.generateAccessToken(claims);
        String refreshToken = jwtUtil.generateRefreshToken(claims);

        // 更新最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(user);

        Map<String, String> tokenMap = new HashMap<>();
        tokenMap.put("accessToken", accessToken);
        tokenMap.put("refreshToken", refreshToken);

        log.info("用户登录成功，username: {}", dto.getUsername());
        return tokenMap;
    }

    /**
     * 刷新Token
     *
     * @param refreshToken 刷新Token
     * @return 新的Token信息
     */
    public Map<String, String> refreshToken(String refreshToken) {
        // 验证refreshToken是否在黑名单中
        String blacklistKey = TOKEN_BLACKLIST_PREFIX + refreshToken;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey))) {
            throw new RuntimeException("Refresh Token已失效，请重新登录");
        }

        // 解析refreshToken
        Map<String, Object> claims;
        try {
            claims = jwtUtil.parseToken(refreshToken);
        } catch (Exception e) {
            throw new RuntimeException("Refresh Token无效或已过期");
        }

        // 验证token类型
        String tokenType = (String) claims.get("tokenType");
        if (!"refresh".equals(tokenType)) {
            throw new RuntimeException("Token类型错误，请使用Refresh Token");
        }

        // 生成新的Token对
        Map<String, Object> newClaims = new HashMap<>();
        newClaims.put("userId", claims.get("userId"));
        newClaims.put("username", claims.get("username"));
        newClaims.put("role", claims.get("role"));

        String newAccessToken = jwtUtil.generateAccessToken(newClaims);
        String newRefreshToken = jwtUtil.generateRefreshToken(newClaims);

        // 将旧的refreshToken加入黑名单
        addToBlacklist(refreshToken);

        Map<String, String> tokenMap = new HashMap<>();
        tokenMap.put("accessToken", newAccessToken);
        tokenMap.put("refreshToken", newRefreshToken);

        log.info("Token刷新成功");
        return tokenMap;
    }

    /**
     * 用户登出
     *
     * @param token 当前Token
     */
    public void logout(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }

        // 去除Bearer前缀
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        // 将Token加入黑名单
        addToBlacklist(token);
        log.info("用户登出成功");
    }

    /**
     * 验证验证码
     *
     * @param captchaId   验证码ID
     * @param captchaCode 验证码
     */
    private void validateCaptcha(String captchaId, String captchaCode) {
        String redisKey = CAPTCHA_PREFIX + captchaId;
        String cachedCode = redisTemplate.opsForValue().get(redisKey);

        if (cachedCode == null) {
            throw new RuntimeException("验证码已过期，请重新获取");
        }

        // 删除已使用的验证码
        redisTemplate.delete(redisKey);

        if (!cachedCode.equalsIgnoreCase(captchaCode)) {
            throw new RuntimeException("验证码错误");
        }
    }

    /**
     * 将Token加入黑名单
     *
     * @param token Token字符串
     */
    private void addToBlacklist(String token) {
        // 存入Redis
        try {
            long expiration = jwtUtil.getExpiration(token);
            long ttl = expiration - System.currentTimeMillis();
            if (ttl > 0) {
                redisTemplate.opsForValue().set(
                        TOKEN_BLACKLIST_PREFIX + token,
                        "1",
                        ttl,
                        TimeUnit.MILLISECONDS
                    );
            }
        } catch (Exception e) {
            log.warn("解析Token过期时间失败，使用默认过期时间", e);
            redisTemplate.opsForValue().set(
                    TOKEN_BLACKLIST_PREFIX + token,
                    "1",
                    24,
                    TimeUnit.HOURS
            );
        }

        // 同时存入数据库持久化
        TokenBlacklist blacklist = new TokenBlacklist();
        blacklist.setToken(token);
        blacklist.setExpireTime(LocalDateTime.now().plusHours(24));
        blacklist.setCreateTime(LocalDateTime.now());
        tokenBlacklistMapper.insert(blacklist);
    }
}
