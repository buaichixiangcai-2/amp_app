package com.apm.sdk.core;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * APM SDK 配置属性
 */
@Data
@ConfigurationProperties(prefix = "apm.agent")
public class ApmProperties {

    /** 应用名称（必填） */
    private String serviceName;

    /** APM Server 地址 */
    private String serverUrl = "http://localhost:8080";

    /** 应用 Key */
    private String appKey;

    /** 应用 Secret */
    private String appSecret;

    /** 采样率 0~1 */
    private double sampleRate = 1.0;

    /** 上报间隔（毫秒） */
    private long reportInterval = 3000;

    /** 批量上报条数 */
    private int reportBatchSize = 50;

    /** 内存队列容量 */
    private int maxQueueSize = 10000;

    /** 心跳间隔（毫秒） */
    private long heartbeatInterval = 30000;

    /** 脱敏配置 */
    private Desensitize desensitize = new Desensitize();

    /** 磁盘兜底配置 */
    private DiskFallback diskFallback = new DiskFallback();

    @Data
    public static class Desensitize {
        private String[] headers = {"Authorization", "Cookie", "X-Token"};
        private String[] params = {"password", "token", "secret"};
        private boolean sqlParams = true;
    }

    @Data
    public static class DiskFallback {
        private boolean enabled = true;
        private String path = "/tmp/apm-queue";
        private int maxSizeMb = 100;
    }
}
