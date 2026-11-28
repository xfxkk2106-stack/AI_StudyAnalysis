package com.studyanalysis.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT工具类
 * 使用jjwt库实现JWT令牌的生成、验证和解析
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpiration;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    /**
     * 获取签名密钥
     * 使用HMAC-SHA算法生成密钥
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成访问令牌
     *
     * @param username 用户名
     * @param role     用户角色
     * @return JWT访问令牌
     */
    public String generateAccessToken(String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        claims.put("tokenType", "access");
        return createToken(claims, username, accessTokenExpiration);
    }

    /**
     * 生成访问令牌（使用自定义声明）
     *
     * @param claims 自定义声明信息（需包含username或subject）
     * @return JWT访问令牌
     */
    public String generateAccessToken(Map<String, Object> claims) {
        claims.put("tokenType", "access");
        String subject = (String) claims.get("username");
        return createToken(claims, subject, accessTokenExpiration);
    }

    /**
     * 生成刷新令牌
     *
     * @param username 用户名
     * @return JWT刷新令牌
     */
    public String generateRefreshToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("tokenType", "refresh");
        return createToken(claims, username, refreshTokenExpiration);
    }

    /**
     * 生成刷新令牌（使用自定义声明）
     *
     * @param claims 自定义声明信息（需包含username或subject）
     * @return JWT刷新令牌
     */
    public String generateRefreshToken(Map<String, Object> claims) {
        claims.put("tokenType", "refresh");
        String subject = (String) claims.get("username");
        return createToken(claims, subject, refreshTokenExpiration);
    }

    /**
     * 创建JWT令牌
     *
     * @param claims     声明信息
     * @param subject    主题（用户名）
     * @param expiration 过期时间（毫秒）
     * @return JWT令牌
     */
    private String createToken(Map<String, Object> claims, String subject, long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 验证JWT令牌
     *
     * @param token JWT令牌
     * @return 令牌是否有效
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (SecurityException e) {
            // 无效的JWT签名
            logError("Invalid JWT signature", e);
        } catch (MalformedJwtException e) {
            // 无效的JWT令牌
            logError("Malformed JWT token", e);
        } catch (ExpiredJwtException e) {
            // JWT令牌已过期
            logError("Expired JWT token", e);
        } catch (UnsupportedJwtException e) {
            // 不支持的JWT令牌
            logError("Unsupported JWT token", e);
        } catch (IllegalArgumentException e) {
            // JWT令牌为空
            logError("JWT claims string is empty", e);
        }
        return false;
    }

    /**
     * 从令牌中提取用户名
     *
     * @param token JWT令牌
     * @return 用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.getSubject();
    }

    /**
     * 从令牌中提取用户角色
     *
     * @param token JWT令牌
     * @return 用户角色
     */
    public String getRoleFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.get("role", String.class);
    }

    /**
     * 从令牌中提取用户ID
     *
     * @param token JWT令牌
     * @return 用户ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        Object userId = claims.get("userId");
        if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        } else if (userId instanceof Long) {
            return (Long) userId;
        } else if (userId instanceof Number) {
            return ((Number) userId).longValue();
        }
        return null;
    }

    /**
     * 从令牌中提取声明信息
     *
     * @param token JWT令牌
     * @return 声明信息
     */
    private Claims getClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 解析JWT令牌，返回所有声明信息
     *
     * @param token JWT令牌
     * @return 声明信息Map
     */
    public Map<String, Object> parseToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return new HashMap<>(claims);
    }

    /**
     * 获取JWT令牌的过期时间戳
     *
     * @param token JWT令牌
     * @return 过期时间戳（毫秒）
     */
    public long getExpiration(String token) {
        Claims claims = getClaimsFromToken(token);
        Date expiration = claims.getExpiration();
        return expiration.getTime();
    }

    /**
     * 记录错误日志
     *
     * @param message 错误信息
     * @param e       异常
     */
    private void logError(String message, Exception e) {
        System.err.println(message + ": " + e.getMessage());
    }
}
