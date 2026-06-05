package com.apm.common.response;

import com.apm.common.constant.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private int code;

    private String msg;

    private T data;

    private Long timestamp;

    /**
     * Success with no data
     */
    public static <T> R<T> ok() {
        return new R<>(0, "success", null, System.currentTimeMillis());
    }

    /**
     * Success with data
     */
    public static <T> R<T> ok(T data) {
        return new R<>(0, "success", data, System.currentTimeMillis());
    }

    /**
     * Success with custom message and data
     */
    public static <T> R<T> ok(String msg, T data) {
        return new R<>(0, msg, data, System.currentTimeMillis());
    }

    /**
     * Failure with error code and message
     */
    public static <T> R<T> fail(int code, String msg) {
        return new R<>(code, msg, null, System.currentTimeMillis());
    }

    /**
     * Failure from ErrorCode enum
     */
    public static <T> R<T> fail(ErrorCode errorCode) {
        return new R<>(errorCode.getCode(), errorCode.getMessage(), null, System.currentTimeMillis());
    }
}