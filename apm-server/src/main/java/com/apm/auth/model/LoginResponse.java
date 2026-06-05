package com.apm.auth.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginResponse {

    private String accessToken;

    private String refreshToken;

    @Builder.Default
    private String tokenType = "Bearer";

    private long expiresIn;

    private UserInfo user;

    @Data
    @Builder
    public static class UserInfo {

        private Long id;

        private String username;

        private String role;
    }
}
