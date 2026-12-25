package com.hrm.common.utils;

import cn.hutool.crypto.digest.BCrypt;

/**
 * 密码安全工具：BCrypt 加盐哈希。
 *
 * 设计要点（渐进迁移）：
 *  - 新密码一律 BCrypt 哈希后入库，数据库里看不到明文；
 *  - 历史遗留的明文密码仍可登录（matches 兼容比对），登录成功后立即升级为哈希；
 *  - BCrypt 自带随机盐，同一密码两次哈希结果不同，彩虹表无效；
 *  - 校验用 checkpw，不存在“解密”，库被拖走也还原不出密码。
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    /** 明文 → BCrypt 哈希（$2a$ 开头，60 位） */
    public static String encode(String raw) {
        return BCrypt.hashpw(raw, BCrypt.gensalt());
    }

    /** 校验：已哈希走 checkpw；遗留明文走等值比对（登录成功后会被升级为哈希） */
    public static boolean matches(String raw, String stored) {
        if (raw == null || stored == null) return false;
        if (isHashed(stored)) {
            try {
                return BCrypt.checkpw(raw, stored);
            } catch (Exception e) {
                return false;
            }
        }
        return stored.equals(raw);
    }

    /** 是否已经是 BCrypt 哈希 */
    public static boolean isHashed(String stored) {
        return stored != null
                && (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$"));
    }
}