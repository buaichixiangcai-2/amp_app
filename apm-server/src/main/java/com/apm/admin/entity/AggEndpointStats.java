package com.apm.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("agg_endpoint_stats")
public class AggEndpointStats {

    @TableId
    private Long id;

    private Long appId;

    private String name;

    private String method;

    private LocalDateTime windowStart;

    private Long callCount;

    private Long errorCount;

    private Integer p50Ms;

    private Integer p95Ms;

    private Integer p99Ms;

    private Integer maxMs;

    private Integer avgMs;
}
