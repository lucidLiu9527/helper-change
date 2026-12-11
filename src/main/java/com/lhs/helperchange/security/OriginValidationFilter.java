package com.lhs.helperchange.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * 写操作来源校验（CSRF 缓解）。
 * <p>项目使用 HttpOnly Cookie 认证且全局关闭了 CSRF Token，因此对
 * 非安全方法（POST/PUT/DELETE/PATCH）校验请求来源：</p>
 * <ul>
 *   <li>携带 Origin/Referer 时，其源必须命中 {@code helper.cors.allowed-origins}；</li>
 *   <li>两者均缺失时放行（非浏览器客户端，如 curl / 自动化测试，
 *       此类请求不含 Cookie 语义，仍需通过登录认证）。</li>
 * </ul>
 * <p>浏览器跨站请求一定携带 Origin 或 Referer，因此可有效拦截 CSRF。</p>
 */
@Component
public class OriginValidationFilter extends OncePerRequestFilter {

    private static final Set<String> UNSAFE_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    @Value("${helper.cors.allowed-origins:http://localhost:3000,http://127.0.0.1:3000}")
    private String allowedOrigins;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!UNSAFE_METHODS.contains(request.getMethod().toUpperCase(Locale.ROOT))) {
            chain.doFilter(request, response);
            return;
        }

        String origin = request.getHeader("Origin");
        String referer = request.getHeader("Referer");
        if (origin == null && referer == null) {
            chain.doFilter(request, response);
            return;
        }

        String source = origin != null ? normalizeOrigin(origin) : extractOrigin(referer);
        if (source == null || !isAllowed(source)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":205,\"message\":\"请求来源不被允许\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    /** 将 Origin 归一化为 scheme://host:port */
    private String normalizeOrigin(String header) {
        String value = header.trim();
        if ("null".equalsIgnoreCase(value)) {
            return null;
        }
        return extractOrigin(value);
    }

    private String extractOrigin(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(header.trim());
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if ((!"http".equals(scheme) && !"https".equals(scheme)) || uri.getHost() == null) {
                return null;
            }
            StringBuilder sb = new StringBuilder(scheme).append("://").append(uri.getHost());
            if (uri.getPort() != -1) {
                sb.append(':').append(uri.getPort());
            }
            return sb.toString();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean isAllowed(String source) {
        return Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .anyMatch(o -> o.equalsIgnoreCase(source));
    }
}
