package com.lhs.helperchange.config;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Arrays;

/**
 * 构建触发端点的同源守卫。
 * <p>GET 触发构建属于「有副作用的读请求」，且 CSRF 已关闭、Cookie 为 SameSite=Lax
 * （顶层导航会携带 Cookie），因此必须校验请求来源，防止跨站诱导构建。</p>
 * <p>判定规则（Sec-Fetch-Site 由浏览器自动携带，EventSource 无法伪造）：</p>
 * <ul>
 *   <li>非浏览器请求（无 Sec-Fetch-Site）或同源/直接发起：放行（仍需登录）</li>
 *   <li>同站(same-site)/跨站(cross-site)：仅当 Origin/Referer 解析出的源命中
 *       {@code helper.cors.allowed-origins} 白名单时放行</li>
 * </ul>
 */
@Component
public class BuildTriggerGuard {

    @Value("${helper.cors.allowed-origins:http://localhost:3000,http://127.0.0.1:3000}")
    private String allowedOrigins;

    public void assertSameOrigin(HttpServletRequest request) {
        String site = request.getHeader("Sec-Fetch-Site");
        if (site == null || "same-origin".equals(site) || "none".equals(site)) {
            return;
        }
        String origin = extractOrigin(request.getHeader("Origin"));
        if (origin == null) {
            origin = extractOrigin(request.getHeader("Referer"));
        }
        // 同站/跨站请求必须携带可识别且在白名单内的源；
        // 无 Origin 的顶层导航（典型 CSRF 诱导点击）一律拒绝
        if (origin == null || !isAllowed(origin)) {
            throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(), "拒绝跨站构建请求");
        }
    }

    /** 从 Origin/Referer 头中解析 scheme://host:port 形式的源 */
    private String extractOrigin(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(header.trim());
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
            if (!"http".equals(scheme) && !"https".equals(scheme) || uri.getHost() == null) {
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

    private boolean isAllowed(String origin) {
        return Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .anyMatch(o -> o.equalsIgnoreCase(origin));
    }
}
