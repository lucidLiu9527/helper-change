package com.lhs.helperchange.config;

import com.lhs.helperchange.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class AdminUserInitializer implements ApplicationRunner {

    private static final Set<String> WEAK_PASSWORDS =
            Set.of("admin123", "123456", "password", "admin", "12345678");

    private final AdminUserService adminUserService;

    @Value("${helper.admin.username}")
    private String defaultUsername;

    @Value("${helper.admin.password}")
    private String defaultPassword;

    /** 生产环境（application-prod.yaml 置为 false）禁止以默认弱口令启动 */
    @Value("${helper.admin.allow-default-password:true}")
    private boolean allowDefaultPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (!allowDefaultPassword && WEAK_PASSWORDS.contains(defaultPassword)) {
            throw new IllegalStateException(
                    "检测到默认管理员口令，请通过 ADMIN_PASSWORD 设置强口令后再启动");
        }
        adminUserService.createUserIfAbsent(defaultUsername, defaultPassword);
    }
}
