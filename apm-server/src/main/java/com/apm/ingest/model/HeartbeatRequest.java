package com.apm.ingest.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SDK 心跳请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatRequest {

    private String host;
    private String ip;
    private String sdkVersion;
    private String javaVersion;
    private Object metrics;
}
