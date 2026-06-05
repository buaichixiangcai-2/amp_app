package com.apm.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("spans")
public class Span {

    @TableId
    private Long id;

    private String traceId;

    private String spanId;

    private String parentSpanId;

    private Long appId;

    private String type;

    private String name;

    private String method;

    private String url;

    private Integer statusCode;

    private Integer durationMs;

    private String clientIp;

    private String host;

    private String errorType;

    private String errorStack;

    private String props;

    private LocalDateTime startTime;

    private LocalDateTime createdAt;
}
