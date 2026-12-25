package com.hrm.common.utils;

import cn.hutool.core.exceptions.ValidateException;
import cn.hutool.jwt.JWTUtil;
import cn.hutool.jwt.JWTValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.UUID;

@Component
public class JwtTemplate {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Integer expiration;

    public String createToken(Map<String, Object> payload) {
        return createToken(payload, expiration);
    }

    public String createToken(Map<String, Object> payload, int hours) {
        return createTokenBySeconds(payload, hours * 60 * 60);
    }

    public String createTokenBySeconds(Map<String, Object> payload, int seconds) {
        Long exp = System.currentTimeMillis() / 1000 + seconds;
        payload.put("exp", exp);
        payload.put("iat", System.currentTimeMillis() / 1000);
        payload.put("jti", UUID.randomUUID().toString().replace("-", ""));

        return JWTUtil.createToken(payload, secret.getBytes());
    }

    public Boolean expired(String token){
        try {
            JWTValidator.of(token).validateDate();
            return false;
        } catch(ValidateException e){
            return true;
        }
    }

    public Boolean verifyToken(String token) {
        // 畸形/被篡改的 token 可能触发解析异常，一律按验签失败处理，避免把异常抛给过滤器
        try {
            return JWTUtil.verify(token, secret.getBytes());
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Object> parseToken(String token) {
        Map<String, Object> map = JWTUtil.parseToken(token).getPayloads();
        return map;
    }
}