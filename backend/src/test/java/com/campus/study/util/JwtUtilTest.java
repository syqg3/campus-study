package com.campus.study.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    @DisplayName("生成的 token 应包含用户编号、用户名与角色声明")
    void generateAndParseShouldContainClaims() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 2);

        String token = jwtUtil.generate(1025L, "ch5demo", 1);
        Claims claims = jwtUtil.parse(token);

        assertEquals("1025", claims.getSubject());
        assertEquals("ch5demo", claims.get("username"));
        assertNotNull(claims.get("role"));
        assertTrue(claims.get("role") instanceof Number);
        assertEquals(1, ((Number) claims.get("role")).intValue());
        assertTrue(claims.getExpiration().after(new Date()));
    }

    @Test
    @DisplayName("旧版本无 role 声明的 token 仍可解析，角色声明为 null")
    void legacyTokenWithoutRoleClaimShouldBeParseable() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 2);
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String legacyToken = Jwts.builder()
                .subject("1025")
                .claim("username", "ch5demo")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();

        Claims claims = jwtUtil.parse(legacyToken);

        assertEquals("1025", claims.getSubject());
        assertNull(claims.get("role"));
    }

    @Test
    @DisplayName("过期 token 解析应抛出 ExpiredJwtException")
    void expiredTokenShouldBeRejected() {
        JwtUtil expiredJwtUtil = new JwtUtil(SECRET, -1);
        String token = expiredJwtUtil.generate(1025L, "ch5demo", 1);

        assertThrows(ExpiredJwtException.class, () -> expiredJwtUtil.parse(token));
    }

    @Test
    @DisplayName("被篡改的 token 解析应抛出 JwtException")
    void tamperedTokenShouldBeRejected() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 2);
        String token = jwtUtil.generate(1025L, "ch5demo", 1);
        String tampered = token.substring(0, token.length() - 1)
                + (token.endsWith("a") ? "b" : "a");

        assertThrows(JwtException.class, () -> jwtUtil.parse(tampered));
    }

    @Test
    @DisplayName("使用不同密钥签发的 token 应被拒绝")
    void tokenSignedWithAnotherSecretShouldBeRejected() {
        JwtUtil issuer = new JwtUtil("abcdefghijklmnopqrstuvwxyz123456", 2);
        JwtUtil verifier = new JwtUtil(SECRET, 2);
        String token = issuer.generate(1025L, "ch5demo", 1);

        assertThrows(JwtException.class, () -> verifier.parse(token));
    }
}
