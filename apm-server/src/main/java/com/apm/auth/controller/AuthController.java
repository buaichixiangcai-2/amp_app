package com.apm.auth.controller;

import com.apm.admin.entity.User;
import com.apm.admin.service.UserService;
import com.apm.auth.model.LoginRequest;
import com.apm.auth.model.LoginResponse;
import com.apm.auth.model.RefreshResponse;
import com.apm.auth.service.JwtService;
import com.apm.common.constant.ErrorCode;
import com.apm.common.exception.BusinessException;
import com.apm.common.response.R;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import lombok.Data;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UserService userService;

    public AuthController(JwtService jwtService, PasswordEncoder passwordEncoder, UserService userService) {
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.userService = userService;
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = userService.getByUsername(request.getUsername());
        if (user == null) {
            return R.fail(ErrorCode.LOGIN_FAILED);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            return R.fail(ErrorCode.LOGIN_FAILED);
        }

        if (user.getStatus() != 1) {
            return R.fail(2003, "账号已被禁用");
        }

        String accessToken = jwtService.generateAccessToken(user.getUsername(), user.getRole());
        String refreshToken = jwtService.generateRefreshToken(user.getUsername());

        // 更新登录时间
        userService.updateLoginTime(user.getId());

        LoginResponse.UserInfo userInfo = LoginResponse.UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .build();

        LoginResponse response = LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(7200L)
                .user(userInfo)
                .build();

        return R.ok(response);
    }

    /**
     * 刷新 Token
     */
    @PostMapping("/refresh")
    public R<RefreshResponse> refresh(@RequestBody RefreshRequest request) {
        String refreshToken = request.getRefreshToken();
        if (refreshToken == null || refreshToken.isBlank()) {
            return R.fail(ErrorCode.AUTH_REQUIRED);
        }

        try {
            if (!jwtService.isRefreshToken(refreshToken)) {
                return R.fail(2002, "Token 类型错误，需要 refresh_token");
            }

            Claims claims = jwtService.validateToken(refreshToken);
            String username = claims.getSubject();

            User user = userService.getByUsername(username);
            if (user == null) {
                return R.fail(2002, "用户不存在");
            }

            String newAccessToken = jwtService.generateAccessToken(user.getUsername(), user.getRole());
            String newRefreshToken = jwtService.generateRefreshToken(user.getUsername());

            RefreshResponse response = RefreshResponse.builder()
                    .accessToken(newAccessToken)
                    .refreshToken(newRefreshToken)
                    .tokenType("Bearer")
                    .expiresIn(7200L)
                    .build();

            return R.ok(response);
        } catch (JwtException e) {
            return R.fail(ErrorCode.TOKEN_EXPIRED);
        }
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public R<String> register(@Valid @RequestBody RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            return R.fail(ErrorCode.PARAM_MISSING);
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            return R.fail(1002, "密码长度不能少于 6 位");
        }
        try {
            userService.createUser(
                    request.getUsername().trim(),
                    request.getEmail(),
                    request.getPassword(),
                    "dev"
            );
            return R.ok("注册成功");
        } catch (BusinessException e) {
            return R.fail(e.getCode(), e.getMessage());
        }
    }

    @Data
    private static class RegisterRequest {
        private String username;
        private String password;
        private String email;
    }

    @Data
    private static class RefreshRequest {
        private String refreshToken;
    }
}
