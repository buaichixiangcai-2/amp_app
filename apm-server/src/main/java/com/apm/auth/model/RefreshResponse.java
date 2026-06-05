package com.apm.auth.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RefreshResponse {

    private String accessToken;

    private String refreshToken;

    private String tokenType;

    private long expiresIn;
}
