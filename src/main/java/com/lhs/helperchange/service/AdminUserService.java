package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.entity.AdminUser;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.AdminUserMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;

    public AdminUser authenticate(String username, String rawPassword) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED);
        }
        AdminUser user = adminUserMapper.selectOneByQuery(
                QueryWrapper.create().where("username = ?", username.trim()));
        if (user == null || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BusinessException(ResultCodeEnum.UNAUTHORIZED);
        }
        return user;
    }

    public void createUserIfAbsent(String username, String rawPassword) {
        long count = adminUserMapper.selectCountByQuery(QueryWrapper.create());
        if (count > 0) {
            return;
        }
        AdminUser user = AdminUser.builder()
                .username(username.trim())
                .passwordHash(passwordEncoder.encode(rawPassword))
                .build();
        adminUserMapper.insert(user);
    }
}
