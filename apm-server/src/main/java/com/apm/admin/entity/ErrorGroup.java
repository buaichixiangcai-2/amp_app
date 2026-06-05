package com.apm.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("error_groups")
public class ErrorGroup {

    @TableId
    private Long id;

    private Long appId;

    private String fingerprint;

    private String errorType;

    private String message;

    private String stackSummary;

    private LocalDateTime firstSeen;

    private LocalDateTime lastSeen;

    private Long count;
}
