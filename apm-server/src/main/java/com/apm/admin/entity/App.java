package com.apm.admin.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("apps")
public class App {

    @TableId
    private Long id;

    private String name;

    private String appKey;

    private String secretHash;

    private String secretEncrypted;

    private String description;

    private Integer status;

    private BigDecimal sampleRate;

    private LocalDateTime lastHeartbeat;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
