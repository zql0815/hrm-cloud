package com.hrm.client.service;

import com.hrm.common.exception.BusinessException;
import com.hrm.common.exception.ErrorCodeEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 邮箱验证码：Redis 主存 + 内存兜底。
 *
 *  - 主存 Redis：key = hrm:email:code:{邮箱}，TTL 5 分钟由 Redis 自动过期清理，
 *    服务重启验证码不丢，多实例部署天然共享；
 *  - Redis 连不上时自动降级到本地 ConcurrentHashMap（开发机没起 Redis 也能用）；
 *  - 校验通过不立即销毁，5 分钟内允许重试，注册/重置成功后由 clearCode 清除。
 */
@Service
public class EmailCodeService {

    private static final Logger log = LoggerFactory.getLogger(EmailCodeService.class);

    private final JavaMailSender mailSender;
    private final StringRedisTemplate redis;

    @Value("${spring.mail.username}")
    private String sender;

    private static final int EXPIRE_SECONDS = 5 * 60;
    private static final String KEY_PREFIX = "hrm:email:code:";
    private static final Map<String, CodeInfo> FALLBACK = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    public EmailCodeService(JavaMailSender mailSender, StringRedisTemplate redis) {
        this.mailSender = mailSender;
        this.redis = redis;
    }

    public void sendCode(String email) {
        if (email == null || !email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            throw new BusinessException(ErrorCodeEnum.valueOf(ErrorCodeEnum.PARAM_ERROR.getCode()), "邮箱格式不正确");
        }

        String code = String.format("%06d", RANDOM.nextInt(1000000));

        boolean inRedis = false;
        try {
            redis.opsForValue().set(KEY_PREFIX + email, code, EXPIRE_SECONDS, TimeUnit.SECONDS);
            inRedis = true;
            log.info("验证码已写入 Redis：{}", email);
        } catch (Exception e) {
            log.warn("Redis 不可用，验证码降级内存存储：{}", e.getMessage());
        }
        if (!inRedis) {
            FALLBACK.put(email, new CodeInfo(code, System.currentTimeMillis() / 1000 + EXPIRE_SECONDS));
        }

        new Thread(() -> {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(sender);
                msg.setTo(email);
                msg.setSubject("【和序人事系统】注册验证码");
                msg.setText("您的注册验证码是：" + code + "，5分钟内有效，请勿泄露给他人。");
                mailSender.send(msg);
            } catch (Exception e) {
                clearCode(email);
                throw new RuntimeException("邮件发送失败：" + e.getMessage());
            }
        }).start();
    }

    public boolean verifyCode(String email, String code) {
        // 先查 Redis（主存）；Redis 不可用或没有记录时再查本地兜底
        try {
            String v = redis.opsForValue().get(KEY_PREFIX + email);
            if (v != null) return v.equals(code);
        } catch (Exception ignored) {
        }
        CodeInfo info = FALLBACK.get(email);
        if (info == null) return false;
        if (System.currentTimeMillis() / 1000 > info.expireTime) {
            FALLBACK.remove(email);
            return false;
        }
        // 校验通过不立即销毁，5 分钟内允许重试，注册/重置成功后由 clearCode 清除
        return info.code.equals(code);
    }

    public void clearCode(String email) {
        try {
            redis.delete(KEY_PREFIX + email);
        } catch (Exception ignored) {
        }
        FALLBACK.remove(email);
    }

    private static class CodeInfo {
        final String code;
        final long expireTime;
        CodeInfo(String code, long expireTime) {
            this.code = code;
            this.expireTime = expireTime;
        }
    }
}