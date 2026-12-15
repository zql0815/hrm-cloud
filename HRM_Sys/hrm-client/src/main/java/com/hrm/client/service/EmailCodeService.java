package com.hrm.client.service;

import com.hrm.common.exception.BusinessException;
import com.hrm.common.exception.ErrorCodeEnum;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmailCodeService {

    private final JavaMailSender mailSender;

    private static final int EXPIRE_SECONDS = 5 * 60;
    private static final Map<String, CodeInfo> CACHE = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    public EmailCodeService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendCode(String email) {
        if (email == null || !email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            throw new BusinessException(ErrorCodeEnum.valueOf(ErrorCodeEnum.PARAM_ERROR.getCode()), "邮箱格式不正确");
        }

        String code = String.format("%06d", RANDOM.nextInt(1000000));

        CACHE.put(email, new CodeInfo(code, System.currentTimeMillis() / 1000 + EXPIRE_SECONDS));

        new Thread(() -> {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom("2493471782@qq.com");
                msg.setTo(email);
                msg.setSubject("【HRM人事系统】注册验证码");
                msg.setText("您的注册验证码是：" + code + "，5分钟内有效，请勿泄露给他人。");
                mailSender.send(msg);
            } catch (Exception e) {
                CACHE.remove(email);
                throw new RuntimeException("邮件发送失败：" + e.getMessage());
            }
        }).start();
    }

    public boolean verifyCode(String email, String code) {
        CodeInfo info = CACHE.get(email);
        if (info == null) return false;
        if (System.currentTimeMillis() / 1000 > info.expireTime) {
            CACHE.remove(email);
            return false;
        }
        // 校验通过不立即销毁，5 分钟内允许重试，注册/重置成功后由 clearCode 清除
        return info.code.equals(code);
    }

    public void clearCode(String email) {
        CACHE.remove(email);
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
