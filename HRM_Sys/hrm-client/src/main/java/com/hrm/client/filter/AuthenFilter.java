package com.hrm.client.filter;

import cn.hutool.json.JSONUtil;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.exception.BusinessException;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.utils.AssertUtil;
import com.hrm.common.utils.JwtTemplate;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;

@Component
public class AuthenFilter implements jakarta.servlet.Filter {

    @Autowired
    private JwtTemplate jwtTemplate;

    private final String[] whiteList = {
            "/auth/login", "/auth/register", "/auth/logout",
            "/auth/sendEmailCode", "/auth/sendResetCode", "/auth/resetPassword",
            "/ai/health", // AI 配置自检：不登录也能打开，方便排查密钥
            "/system/user/add",
            "/system/dept/all/list",
            "/system/post/all/list",
            "/message/sse", "/message/internal/notify", "/message/internal/broadcast", "/message/internal/business",
            "/message/internal/calendar",
            "/notice/published",
            "/", ".html", ".js", ".css",
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".ico", ".svg"
    };

    private boolean isWhiteList(String uri) {
        if (uri.startsWith("/imgs/")) {
            return true;
        }
        for (String item : whiteList) {
            if (uri.endsWith(item)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String uri = req.getRequestURI();

        if (isWhiteList(uri)) {
            chain.doFilter(request, response);
            return;
        }

        String token = req.getHeader("token");
        try {
            AssertUtil.throwTf(token == null || token.isBlank(), ErrorCodeEnum.TOKEN_IS_EMPTY);
            AssertUtil.throwTf(!jwtTemplate.verifyToken(token), ErrorCodeEnum.TOKEN_IS_ERROR);
            AssertUtil.throwTf(jwtTemplate.expired(token), ErrorCodeEnum.TOKEN_EXPIRED);

            // 管理角色（admin/hr/leader）不允许访问员工客户端接口
            Map<String, Object> payload = jwtTemplate.parseToken(token);
            Object roleKeyObj = payload.get("roleKey");
            if (roleKeyObj != null) {
                String[] roles = roleKeyObj.toString().split(",");
                boolean isAdminSide = Arrays.stream(roles).anyMatch(r ->
                        GlobalConstant.ROLE_KEY_ADMIN.equalsIgnoreCase(r)
                                || GlobalConstant.ROLE_KEY_HR.equalsIgnoreCase(r)
                                || GlobalConstant.ROLE_KEY_LEADER.equalsIgnoreCase(r));
                AssertUtil.throwTf(isAdminSide, ErrorCodeEnum.ROLE_DENIED, "管理账号无权访问员工客户端");
            }
        } catch (BusinessException bex) {
            asyncResponse((HttpServletResponse) response, bex.getErrorCodeEnum(), bex.getMessage());
            return;
        } catch (Exception ex) {
            asyncResponse((HttpServletResponse) response, ErrorCodeEnum.FAIL);
            return;
        }

        chain.doFilter(request, response);
    }

    @SneakyThrows
    private void asyncResponse(HttpServletResponse resp, ErrorCodeEnum errorCodeEnum) {
        asyncResponse(resp, errorCodeEnum, errorCodeEnum.getMsg());
    }

    @SneakyThrows
    private void asyncResponse(HttpServletResponse resp, ErrorCodeEnum errorCodeEnum, String message) {
        ResponseResult<Void> result = ResponseResult.failure(errorCodeEnum.getCode(), message);
        resp.setContentType("application/json;charset=utf-8");
        resp.getWriter().write(JSONUtil.toJsonStr(result));
    }
}