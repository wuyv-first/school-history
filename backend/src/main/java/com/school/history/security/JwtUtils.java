package com.school.history.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * JWT 工具类：签发、解析、校验。
 *
 * <p>密钥与有效期全部来自配置（{@code app.jwt.*} → 环境变量 JWT_SECRET / JWT_EXPIRE_HOURS），
 * 禁止在代码中硬编码。签名算法为 HS256。</p>
 */
@Component
public class JwtUtils {

    /** 载荷中的用户ID键 */
    public static final String CLAIM_USER_ID = "uid";

    /** 载荷中的角色编码键 */
    public static final String CLAIM_ROLES = "roles";

    /** HS256 要求密钥长度不少于 32 字节 */
    private static final int MIN_SECRET_LENGTH = 32;

    private final SecretKey secretKey;

    private final String header;

    private final String tokenPrefix;

    private final long expireSeconds;

    public JwtUtils(@Value("${app.jwt.secret}") String secret,
                    @Value("${app.jwt.expire-hours:24}") long expireHours,
                    @Value("${app.jwt.header:Authorization}") String header,
                    @Value("${app.jwt.token-prefix:Bearer }") String tokenPrefix) {
        byte[] keyBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_LENGTH) {
            // 启动即失败，避免带病运行
            throw new IllegalStateException("JWT 密钥长度不足 32 位，请通过环境变量 JWT_SECRET 注入合规密钥");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.header = header;
        this.tokenPrefix = tokenPrefix;
        this.expireSeconds = expireHours * 3600L;
    }

    /**
     * 为登录用户签发 token。
     *
     * @param loginUser 登录用户
     * @return JWT 字符串
     */
    public String generateToken(LoginUser loginUser) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireSeconds * 1000L);
        return Jwts.builder()
                .subject(loginUser.getUsername())
                .claim(CLAIM_USER_ID, loginUser.getUserId())
                .claim(CLAIM_ROLES, loginUser.getRoleCodes())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析并校验 token（签名、有效期）。
     *
     * @param token JWT 字符串
     * @return 载荷
     * @throws JwtException 签名不合法或已过期时抛出
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从请求头中提取 token（去掉 Bearer 前缀）。
     *
     * @param request HTTP 请求
     * @return token，未携带时返回 null
     */
    public String resolveToken(HttpServletRequest request) {
        String value = request.getHeader(header);
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (StringUtils.hasText(tokenPrefix) && value.startsWith(tokenPrefix)) {
            value = value.substring(tokenPrefix.length());
        }
        value = value.trim();
        return value.isEmpty() ? null : value;
    }

    /**
     * 取 token 中的用户名。
     */
    public String getUsername(Claims claims) {
        return claims.getSubject();
    }

    /**
     * 取 token 中的用户ID。
     */
    public Long getUserId(Claims claims) {
        Object userId = claims.get(CLAIM_USER_ID);
        return userId == null ? null : Long.valueOf(userId.toString());
    }

    /**
     * 取 token 中的角色编码列表（仅用于展示，鉴权以数据库实时角色为准）。
     */
    @SuppressWarnings("unchecked")
    public List<String> getRoles(Claims claims) {
        Object roles = claims.get(CLAIM_ROLES);
        return roles instanceof List ? (List<String>) roles : List.of();
    }

    /**
     * token 有效期（秒）。
     */
    public long getExpireSeconds() {
        return expireSeconds;
    }

    /**
     * 请求头名称。
     */
    public String getHeader() {
        return header;
    }
}
