package com.apm.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("alert_events")
public class AlertEvent {

    @TableId
    private Long id;

    private Long ruleId;

    private Long appId;

    private String level;

    private BigDecimal value;

    private String message;

    private String status;

    private LocalDateTime firedAt;

    private LocalDateTime resolvedAt;
}
