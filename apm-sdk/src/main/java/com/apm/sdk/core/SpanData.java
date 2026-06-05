package com.apm.sdk.core;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.Map;

/**
 * SDK 采集的 span 数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpanData {

    private String traceId;
    private String spanId;
    private String parentSpanId;
    private String type;       // http / sql / custom
    private String name;       // 接口名 / SQL 摘要
    private String method;     // GET / POST / ...
    private String url;
    private Integer statusCode;
    private Integer durationMs;
    private String clientIp;
    private String host;
    private String errorType;
    private String errorStack;
    private Map<String, Object> props;
    private long startTime;
}
