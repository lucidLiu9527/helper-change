package com.lhs.helperchange.config;

import com.lhs.helperchange.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminUserInitializer implements ApplicationRunner {

    private final AdminUserService adminUserService;

    @Value("${helper.admin.username}")
    private String defaultUsername;

    @Value("${helper.admin.password}")
    private String defaultPassword;

    @Override
    public void run(ApplicationArguments args) {
        adminUserService.createUserIfAbsent(defaultUsername, defaultPassword);
    }
}
