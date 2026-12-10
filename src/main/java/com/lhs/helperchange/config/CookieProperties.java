package com.lhs.helperchange.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "helper.cookie")
public class CookieProperties {

    private String name = "helper_auth";

    private boolean secure = false;

    /** Lax | Strict | None */
    private String sameSite = "Lax";

    private String path = "/";
}
