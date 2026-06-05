package com.apm.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("alert_rules")
public class AlertRule {

    @TableId
    private Long id;

    private Long appId;

    private String name;

    private String metric;

    private String operator;

    private BigDecimal threshold;

    private Integer duration;

    private String level;

    private String channel;

    private String webhookUrl;

    private Integer enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
