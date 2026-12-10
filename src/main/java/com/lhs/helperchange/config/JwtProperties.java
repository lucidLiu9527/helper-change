package com.lhs.helperchange.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "helper.jwt")
public class JwtProperties {

    private String secret = "change-me";

    /** 访问令牌有效期（毫秒），默认 24 小时 */
    private long expirationMs = 86_400_000L;
}
