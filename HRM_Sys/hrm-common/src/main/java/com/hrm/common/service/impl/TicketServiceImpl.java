package com.hrm.common.service.impl;

import cn.hutool.jwt.JWTUtil;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.service.TicketService;
import com.hrm.common.utils.JwtTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 票据用短时效签名凭证实现，两端共用同一套 JWT 密钥，不依赖共享内存。
 * 票据 60 秒内有效；实际防重复消费由前端/跳转流程保证，课程项目够用。
 */
@Service
public class TicketServiceImpl implements TicketService {

    private final JwtTemplate jwtTemplate;

    @Value("${jwt.secret}")
    private String secret;

    public TicketServiceImpl(JwtTemplate jwtTemplate) {
        this.jwtTemplate = jwtTemplate;
    }

    @Override
    public String issueTicket(LoginVO vo) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ticket", true);
        payload.put("userId", vo.getUserId());
        payload.put("username", vo.getUsername());
        payload.put("roleKey", vo.getRoleKey());
        // 注意：不要放头像等大字段，否则票据过长会导致地址栏 URL 超限、页面 400
        return jwtTemplate.createTokenBySeconds(payload, 60);
    }

    @Override
    public LoginVO consumeTicket(String ticket) {
        if (ticket == null || ticket.isBlank()) return null;
        try {
            if (!jwtTemplate.verifyToken(ticket) || jwtTemplate.expired(ticket)) return null;
            Map<String, Object> p = jwtTemplate.parseToken(ticket);
            if (!Boolean.TRUE.equals(p.get("ticket"))) return null;

            LoginVO vo = new LoginVO();
            vo.setUserId(toLong(p.get("userId")));
            vo.setUsername(str(p.get("username")));
            vo.setRoleKey(str(p.get("roleKey")));
            vo.setAvatar(str(p.get("avatar")));
            // 票据本身不能当登录 token 用，登录 token 留空，由管理端按账号重新签发
            vo.setToken(null);
            return vo;
        } catch (Exception e) {
            return null;
        }
    }

    private Long toLong(Object o) {
        if (o == null) return null;
        return Long.valueOf(String.valueOf(o));
    }

    private String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
