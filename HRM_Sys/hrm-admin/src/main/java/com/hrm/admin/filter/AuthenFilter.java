//package com.hrm.admin.filter;
//
//import cn.hutool.json.JSONUtil;
//import com.hrm.common.dto.ResponseResult;
//import com.hrm.common.exception.BusinessException;
//import com.hrm.common.exception.ErrorCodeEnum;
//import com.hrm.common.utils.AssertUtil;
//import com.hrm.common.utils.JwtTemplate;
//import jakarta.servlet.FilterChain;
//import jakarta.servlet.ServletException;
//import jakarta.servlet.ServletRequest;
//import jakarta.servlet.ServletResponse;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//import lombok.SneakyThrows;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//
//import java.io.IOException;
//
///**
// * 登录鉴权过滤器：白名单直接放行，其余请求校验请求头 token
// */
//@Component
//public class AuthenFilter implements jakarta.servlet.Filter {
//
//    @Autowired
//    private JwtTemplate jwtTemplate;
//
//    /** 白名单：登录、注册、退出以及静态资源 */
//    private final String[] whiteList = {
//            "/system/user/login",
//            ".html", ".js", ".css",
//            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".ico", ".svg"
//    };
//
//    private boolean isWhiteList(String uri) {
//        for (String item : whiteList) {
//            if (uri.endsWith(item)) {
//                return true;
//            }
//        }
//        return false;
//    }
//
//    @Override
//    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
//            throws IOException, ServletException {
//        HttpServletRequest req = (HttpServletRequest) request;
//        String uri = req.getRequestURI();
//
//        if (isWhiteList(uri)) {
//            chain.doFilter(request, response);
//            return;
//        }
//
//        String token = req.getHeader("token");
//        try {
//            // 令牌是否为空
//            AssertUtil.throwTf(token == null || token.isBlank(), ErrorCodeEnum.TOKEN_IS_EMPTY);
//            // 令牌是否被篡改
//            AssertUtil.throwTf(!jwtTemplate.verifyToken(token), ErrorCodeEnum.TOKEN_IS_ERROR);
//            // 令牌是否过期
//            AssertUtil.throwTf(jwtTemplate.expired(token), ErrorCodeEnum.TOKEN_EXPIRED);
//        } catch (BusinessException bex) {
//            asyncResponse((HttpServletResponse) response, bex.getErrorCodeEnum());
//            return;
//        } catch (Exception ex) {
//            asyncResponse((HttpServletResponse) response, ErrorCodeEnum.FAIL);
//            return;
//        }
//
//        chain.doFilter(request, response);
//    }
//
//    @SneakyThrows
//    private void asyncResponse(HttpServletResponse resp, ErrorCodeEnum errorCodeEnum) {
//        ResponseResult<Void> result = ResponseResult.failure(errorCodeEnum.getCode(), errorCodeEnum.getMsg());
//        resp.setContentType("application/json;charset=utf-8");
//        resp.getWriter().write(JSONUtil.toJsonStr(result));
//    }
//}
