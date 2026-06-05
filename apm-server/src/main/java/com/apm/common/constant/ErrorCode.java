package com.apm.common.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {

    SUCCESS(0, "success"),

    // 1xxx — parameter errors
    PARAM_MISSING(1001, "required parameter is missing"),
    PARAM_INVALID(1002, "parameter value is invalid"),
    PARAM_FORMAT(1003, "parameter format error"),

    // 2xxx — authentication / authorization errors
    AUTH_REQUIRED(2001, "authentication required"),
    TOKEN_EXPIRED(2002, "token has expired"),
    NO_PERMISSION(2003, "no permission to access this resource"),

    // 3xxx — application / SDK errors
    APP_NOT_FOUND(3001, "application not found"),
    APP_DISABLED(3002, "application is disabled"),
    SIGN_INVALID(3003, "signature verification failed"),
    TIMESTAMP_EXPIRED(3004, "request timestamp has expired"),
    RATE_LIMITED(3005, "rate limit exceeded"),
    LOGIN_FAILED(3006, "login failed, invalid username or password"),
    USER_EXISTS(3007, "user already exists"),

    // 4xxx — server internal errors
    SERVER_ERROR(4001, "internal server error"),
    DB_ERROR(4002, "database error"),
    REDIS_ERROR(4003, "redis error");

    private final int code;

    private final String message;
}
