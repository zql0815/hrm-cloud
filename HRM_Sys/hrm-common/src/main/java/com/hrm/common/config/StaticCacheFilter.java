package com.hrm.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 给静态资源补上浏览器缓存头：
 * - /vendor/** 体积大且很少变，缓存 30 天；
 * - /css /js /img 缓存 1 小时（带 ?v= 版本号的资源改版后 URL 会变，不受影响）；
 * - sitecfg.js 每次都要读最新的隧道地址，禁止缓存。
 * 原全局配置是 no-cache，跨洋隧道下每个资源每次都要重新请求约 1 秒，页面切换/刷新会明显卡顿。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class StaticCacheFilter extends OncePerRequestFilter {

    private static final String HEADER = "Cache-Control";
    private static final String VENDOR_CACHE = "public, max-age=2592000";
    private static final String ASSET_CACHE = "public, max-age=3600";
    private static final String NO_STORE = "no-store, no-cache, must-revalidate";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        String cacheControl = resolveCacheControl(uri);
        if (cacheControl == null) {
            chain.doFilter(request, response);
            return;
        }
        chain.doFilter(request, new HttpServletResponseWrapper(response) {
            @Override
            public void setHeader(String name, String value) {
                if (HEADER.equalsIgnoreCase(name)) {
                    super.setHeader(name, cacheControl);
                    return;
                }
                super.setHeader(name, value);
            }

            @Override
            public void addHeader(String name, String value) {
                if (HEADER.equalsIgnoreCase(name)) {
                    super.setHeader(name, cacheControl);
                    return;
                }
                super.addHeader(name, value);
            }
        });
    }

    private String resolveCacheControl(String uri) {
        if (uri == null) return null;
        if (uri.endsWith("/sitecfg.js")) return NO_STORE;
        if (uri.startsWith("/vendor/")) return VENDOR_CACHE;
        if (uri.startsWith("/css/") || uri.startsWith("/js/") || uri.startsWith("/img/")
                || uri.startsWith("/imgs/") || uri.startsWith("/avatar/")) {
            return ASSET_CACHE;
        }
        return null;
    }
}