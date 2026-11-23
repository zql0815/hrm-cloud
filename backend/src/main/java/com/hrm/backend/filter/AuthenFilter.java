//package com.hrm.backend.filter;
//
//import cn.hutool.json.JSONUtil;
//import com.hrm.backend.dto.ResponseResult;
//import com.hrm.backend.exception.BusinessException;
//import com.hrm.backend.exception.ErrorCodeEnum;
//import com.hrm.backend.utils.AssertUtil;
//import com.hrm.backend.utils.JwtTemplate;
//import jakarta.servlet.*;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//import lombok.SneakyThrows;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//
//import java.io.IOException;
//
//@Component
//public class AuthenFilter implements Filter {
//    @Autowired
//    private JwtTemplate jwtTemplate;
//
//    private final String[] whiteList = {"/userInfo/login", "/userInfo/register", "/userInfo/logout",
//            ".html", ".js", ".css",
//            ".jpg", ".png", ".gif", ".bmp", "ico", "icon", "jpeg", ".svg"};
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
//    public void doFilter(ServletRequest request,
//                         ServletResponse response,
//                         FilterChain chain) throws IOException, ServletException {
//        //1.获取用户请求的资源路径uri
//        HttpServletRequest req = (HttpServletRequest) request;
//        String uri = req.getRequestURI();
//        System.out.println("用户请求的资源路径uri = " + uri);
//
//        //判断请求路径是不是在白名单中，如果是就放行， 如果不是验证token是否有效
//        if (isWhiteList(uri)) {
//            chain.doFilter(request, response);
//            return;
//        }
//
//        //3.从请求头获取token
//        String token = req.getHeader("token");
//
//        try {
//            //判断token是否为空
//            AssertUtil.throwTf(token == null, ErrorCodeEnum.TOKEN_IS_EMPTY);
//            //判断token是否被篡改
//            AssertUtil.throwTf(!jwtTemplate.verifyToken(token), ErrorCodeEnum.TOKEN_IS_ERROR);
//            //判断token是否过期
//            AssertUtil.throwTf(jwtTemplate.expired(token), ErrorCodeEnum.TOKEN_EXPIRED);
//        }catch (BusinessException bex){
//            asyncResponse((HttpServletResponse) response,
//                    bex.getErrorCodeEnum());
//            return;
//        }catch (Exception ex){
//            asyncResponse((HttpServletResponse) response,
//                    ErrorCodeEnum.FAIL.getCode(), ex.getMessage());
//            return;
//        }
//
//        chain.doFilter(request, response);
//    }
//
//    @SneakyThrows
//    private void asyncResponse(HttpServletResponse resp, ErrorCodeEnum errorCodeEnum) {
//        asyncResponse(resp, errorCodeEnum.getCode(), errorCodeEnum.getMsg());
//    }
//
//    @SneakyThrows
//    private void asyncResponse(HttpServletResponse resp, String code, String msg) {
//        ResponseResult result = ResponseResult.failure(code,
//                msg);
//
//        String json = JSONUtil.toJsonStr(result);
//
//        resp.setContentType("application/json;charset=utf-8");
//        resp.getWriter().write(json);
//    }
//}