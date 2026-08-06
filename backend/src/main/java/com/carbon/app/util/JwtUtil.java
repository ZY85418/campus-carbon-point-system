package com.carbon.app.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Component
public class JwtUtil {
    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    // 修复：默认密钥长度改为32字节以上
    @Value("${jwt.secret:carbon_default_secret_2025_abcdefghijklmnopqrstuvwxyz}")
    private String secret;

    @Value("${jwt.expiration:86400000}") // 默认24小时，避免配置缺失报错
    private Long expiration;

    // 获取签名密钥（修复：移除自动补全，强制校验密钥长度）
    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        // 强制校验：HS256要求密钥至少32字节，不自动补全（避免签名不一致）
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT密钥长度必须至少32字节！请检查配置项jwt.secret");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    // ========== 新增：带角色的Token生成方法（兼容原有参数） ==========
    public String generateToken(Long userId, String studentId, String username, Double carbonPoints, String role) {
        // 前置校验：关键参数非空
        if (userId == null) {
            throw new IllegalArgumentException("生成Token失败：userId不能为空");
        }
        if (studentId == null || studentId.isEmpty()) {
            throw new IllegalArgumentException("生成Token失败：studentId不能为空");
        }
        if (role == null || role.isEmpty()) {
            throw new IllegalArgumentException("生成Token失败：role不能为空");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("studentId", studentId);
        claims.put("username", username);
        claims.put("carbonPoints", carbonPoints);
        claims.put("role", role); // 新增：加入角色信息

        return Jwts.builder()
                .setClaims(claims)          // 自定义载荷
                .setSubject(studentId)      // 主题存学号
                .setIssuedAt(new Date())    // 签发时间
                .setExpiration(new Date(System.currentTimeMillis() + expiration)) // 过期时间
                .signWith(getSigningKey(), SignatureAlgorithm.HS256) // 签名
                .compact();
    }

    // ========== 保留原有生成方法（避免影响旧代码） ==========
    public String generateToken(Long userId, String studentId, String username, Double carbonPoints) {
        return generateToken(userId, studentId, username, carbonPoints, "USER"); // 默认普通用户
    }

    // ========== 新增：从Token中提取角色 ==========
    public String extractRole(String token) {
        try {
            // 1. 先校验token非空
            if (token == null || token.isEmpty()) {
                throw new RuntimeException("Token不能为空");
            }

            // 2. 提取role并校验非空
            String role = extractClaim(token, claims -> claims.get("role", String.class));
            if (role == null || role.isEmpty()) {
                throw new RuntimeException("Token中未包含有效的role");
            }

            return role;
        } catch (ExpiredJwtException e) {
            throw new RuntimeException("Token已过期：" + e.getMessage(), e);
        } catch (UnsupportedJwtException e) {
            throw new RuntimeException("Token格式不支持：" + e.getMessage(), e);
        } catch (MalformedJwtException e) {
            throw new RuntimeException("Token格式错误：" + e.getMessage(), e);
        } catch (SignatureException e) {
            throw new RuntimeException("Token签名验证失败：" + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Token参数非法：" + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("提取role失败：" + e.getMessage(), e);
        }
    }

    // 从token中提取学号
    public String extractStudentId(String token) {
        try {
            String studentId = extractClaim(token, Claims::getSubject);
            if (studentId == null || studentId.isEmpty()) {
                throw new RuntimeException("Token中未包含有效的studentId");
            }
            return studentId;
        } catch (Exception e) {
            throw new RuntimeException("提取studentId失败：" + e.getMessage(), e);
        }
    }

    // 从token中提取用户ID（核心修复：增加空值校验）
    public Long extractUserId(String token) {
        try {
            // 1. 先校验token非空
            if (token == null || token.isEmpty()) {
                throw new RuntimeException("Token不能为空");
            }

            // 2. 提取userId并校验非空
            Long userId = extractClaim(token, claims -> claims.get("userId", Long.class));
            if (userId == null) {
                throw new RuntimeException("Token中未包含有效的userId");
            }

            return userId;
        } catch (ExpiredJwtException e) {
            throw new RuntimeException("Token已过期：" + e.getMessage(), e);
        } catch (UnsupportedJwtException e) {
            throw new RuntimeException("Token格式不支持：" + e.getMessage(), e);
        } catch (MalformedJwtException e) {
            throw new RuntimeException("Token格式错误：" + e.getMessage(), e);
        } catch (SignatureException e) {
            throw new RuntimeException("Token签名验证失败：" + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Token参数非法：" + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("提取userId失败：" + e.getMessage(), e);
        }
    }

    // 验证token（对比学号+检查过期）
    public Boolean validateToken(String token, String studentId) {
        try {
            if (studentId == null || studentId.isEmpty()) {
                log.error("Token验证失败：待验证的studentId不能为空");
                return false;
            }
            final String extractedStudentId = extractStudentId(token);
            return extractedStudentId.equals(studentId) && !isTokenExpired(token);
        } catch (Exception e) {
            log.error("Token验证失败: {}", e.getMessage());
            return false;
        }
    }

    // 通用验证（仅检查签名和格式，不对比学号）
    public Boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            log.error("Token解析失败: {}", e.getMessage());
            return false;
        }
    }

    // 检查token是否过期
    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // 提取过期时间
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    // 通用方法提取claim
    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    // 提取所有claims（兼容过期token，优化异常信息）
    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.warn("Token已过期，仍提取claims: {}", e.getMessage());
            return e.getClaims(); // 过期token仍返回claims，方便业务判断
        } catch (JwtException | IllegalArgumentException e) {
            log.error("提取Claims失败: {}", e.getMessage());
            throw new RuntimeException("Token解析失败：" + e.getMessage(), e);
        }
    }
}