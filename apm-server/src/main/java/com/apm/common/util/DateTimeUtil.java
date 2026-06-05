package com.apm.common.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 日期时间工具
 */
public final class DateTimeUtil {

    private DateTimeUtil() {
        // utility class
    }

    /**
     * 将 epoch 秒转换为 LocalDateTime
     */
    public static LocalDateTime fromEpochSecond(long epochSecond) {
        return Instant.ofEpochSecond(epochSecond).atZone(ZoneId.systemDefault()).toLocalDateTime();
    }
}
