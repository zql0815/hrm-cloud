package com.hrm.common.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JWT 工具单测：签发、验签、解析、过期判定、篡改拒绝。
 */
class JwtTemplateTest {

    private JwtTemplate jwt;

    @BeforeEach
    void setUp() {
        jwt = new JwtTemplate();
        ReflectionTestUtils.setField(jwt, "secret", "unit-test-secret-0123456789");
        ReflectionTestUtils.setField(jwt, "expiration", 24);
    }

    private Map<String, Object> payload() {
        Map<String, Object> p = new HashMap<>();
        p.put("userId", 1);
        p.put("username", "admin");
        p.put("roleKey", "admin");
        return p;
    }

    @Test
    void createAndVerify() {
        String token = jwt.createTokenBySeconds(payload(), 3600);
        assertTrue(jwt.verifyToken(token));
        assertFalse(jwt.expired(token));
    }

    @Test
    void parsePayload() {
        String token = jwt.createTokenBySeconds(payload(), 3600);
        Map<String, Object> parsed = jwt.parseToken(token);
        assertEquals("admin", String.valueOf(parsed.get("username")));
        assertNotNull(parsed.get("exp"));
        assertNotNull(parsed.get("jti"));
    }

    @Test
    void expiredTokenDetected() {
        // 签发一个已经过期的 token（有效期 -10 秒）
        String token = jwt.createTokenBySeconds(payload(), -10);
        assertTrue(jwt.expired(token));
    }

    @Test
    void tamperedTokenRejected() {
        String token = jwt.createTokenBySeconds(payload(), 3600);
        // 改动 payload 段的一个字符，签名必须校验失败
        String[] parts = token.split("\\.");
        char[] body = parts[1].toCharArray();
        body[0] = body[0] == 'a' ? 'b' : 'a';
        String tampered = parts[0] + "." + new String(body) + "." + parts[2];
        assertFalse(jwt.verifyToken(tampered));
    }
}