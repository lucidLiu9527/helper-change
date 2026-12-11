package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.dto.AuthUserVo;
import com.lhs.helperchange.entity.AdminUser;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.security.AuthCookieService;
import com.lhs.helperchange.security.JwtService;
import com.lhs.helperchange.security.LoginAttemptService;
import com.lhs.helperchange.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证", description = "管理员登录（JWT + HttpOnly Cookie）")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AdminUserService adminUserService;
    private final JwtService jwtService;
    private final AuthCookieService authCookieService;
    private final LoginAttemptService loginAttemptService;

    public AuthController(AdminUserService adminUserService,
                          JwtService jwtService,
                          AuthCookieService authCookieService,
                          LoginAttemptService loginAttemptService) {
        this.adminUserService = adminUserService;
        this.jwtService = jwtService;
        this.authCookieService = authCookieService;
        this.loginAttemptService = loginAttemptService;
    }

    @Operation(summary = "管理员登录")
    @PostMapping("/login")
    public Result<AuthUserVo> login(@RequestBody LoginRequest request,
                                    HttpServletRequest httpRequest,
                                    HttpServletResponse response) {
        // 按 用户名|IP 维度限流，防止口令爆破
        String key = request.getUsername() + "|" + httpRequest.getRemoteAddr();
        loginAttemptService.assertAllowed(key);

        AdminUser user;
        try {
            user = adminUserService.authenticate(request.getUsername(), request.getPassword());
        } catch (BusinessException e) {
            loginAttemptService.recordFailure(key);
            throw e;
        }
        loginAttemptService.clear(key);

        String token = jwtService.createToken(user.getUsername());
        authCookieService.setAuthCookie(response, token);
        return Result.ok(new AuthUserVo(user.getUsername()));
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletResponse response) {
        authCookieService.clearAuthCookie(response);
        return Result.ok();
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public Result<AuthUserVo> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED);
        }
        return Result.ok(new AuthUserVo(authentication.getName()));
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }
}
