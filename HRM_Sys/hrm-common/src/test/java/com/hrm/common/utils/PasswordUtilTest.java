package com.hrm.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 密码工具单测：哈希、校验、遗留明文兼容、加盐随机性。
 */
class PasswordUtilTest {

    @Test
    void encodeProducesBcryptHash() {
        String hash = PasswordUtil.encode("admin123");
        assertTrue(PasswordUtil.isHashed(hash));
        assertNotEquals("admin123", hash);
    }

    @Test
    void matchesHashedPassword() {
        String hash = PasswordUtil.encode("admin123");
        assertTrue(PasswordUtil.matches("admin123", hash));
        assertFalse(PasswordUtil.matches("wrong-pass", hash));
    }

    @Test
    void legacyPlaintextStillMatches() {
        // 老库里还没升级的明文密码：能登录（登录成功后由业务层升级为哈希）
        assertTrue(PasswordUtil.matches("666666", "666666"));
        assertFalse(PasswordUtil.matches("666667", "666666"));
        assertFalse(PasswordUtil.isHashed("666666"));
    }

    @Test
    void saltMakesHashesDifferent() {
        // BCrypt 随机盐：同一密码两次哈希结果不同，但都能校验通过
        String h1 = PasswordUtil.encode("same-pass");
        String h2 = PasswordUtil.encode("same-pass");
        assertNotEquals(h1, h2);
        assertTrue(PasswordUtil.matches("same-pass", h1));
        assertTrue(PasswordUtil.matches("same-pass", h2));
    }

    @Test
    void nullSafe() {
        assertFalse(PasswordUtil.matches(null, "x"));
        assertFalse(PasswordUtil.matches("x", null));
        assertFalse(PasswordUtil.isHashed(null));
    }
}