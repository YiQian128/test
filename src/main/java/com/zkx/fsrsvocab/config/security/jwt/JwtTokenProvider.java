package com.zkx.fsrsvocab.config.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;
import java.util.Date;
import java.util.Optional;
/**
 * JwtTokenProvider：JWT 的签发与解析工具。
 * <p>
 * 职责：
 * <ul>
 *   <li>基于配置的 secret 与 TTL 生成 access token。</li>
 *   <li>解析 token 并提取 userId/email/nickname 等 claim，用于构造 JwtUserPrincipal。</li>
 *   <li>对外暴露 accessTokenTtlSeconds，便于前端显示/刷新策略。</li>
 * </ul>
 */


@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final JwtProperties properties;

    private SecretKey key;
    /**
     * init：执行业务操作（config）。
     */


    @PostConstruct
    public void init() {
        String secret = properties.getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT secret 未配置：请通过配置项 app.jwt.secret 或环境变量 APP_JWT_SECRET 提供（建议 >= 32 字符）");
        }

        // guard against common placeholder values
        String normalized = secret.trim();
        Set<String> placeholders = Set.of(
                "PLEASE_CHANGE_ME_AT_LEAST_32_CHARS_LONG",
                "PLEASE_CHANGE_ME",
                "CHANGE_ME",
                "CHANGEME",
                "changeme"
        );
        if (placeholders.contains(normalized)) {
            throw new IllegalStateException("JWT secret 仍为占位串：请显式配置 app.jwt.secret / APP_JWT_SECRET（建议 >= 32 字符）");
        }

        byte[] secretBytes = normalized.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT secret 过短（HS256 建议 >= 32 字节）：请设置 app.jwt.secret / APP_JWT_SECRET");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }
    /**
     * generateAccessToken：执行业务操作（config）。
     */


    public String generateAccessToken(JwtUserPrincipal principal) {
        Instant now = Instant.now();
        Instant exp = now.plus(properties.getAccessTokenTtl());

        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(String.valueOf(principal.getUserId()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claim("email", principal.getEmail())
                .claim("nickname", principal.getNickname())
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
    /**
     * parse：执行业务操作（config）。
     */


    public Optional<JwtUserPrincipal> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Long userId = Long.valueOf(claims.getSubject());
            String email = claims.get("email", String.class);
            String nickname = claims.get("nickname", String.class);

            return Optional.of(new JwtUserPrincipal(userId, email, nickname));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
    /**
     * accessTokenTtlSeconds：执行业务操作（config）。
     */


    public long accessTokenTtlSeconds() {
        return properties.getAccessTokenTtl().toSeconds();
    }
}
