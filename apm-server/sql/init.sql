-- ============================================================
-- APM Lite 数据库初始化脚本
-- MySQL 8.0+
-- ============================================================

CREATE DATABASE IF NOT EXISTS `apm` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `apm`;

-- -----------------------------------------------------------
-- 1. 应用表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `apps` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name` VARCHAR(128) NOT NULL COMMENT '应用名',
    `app_key` VARCHAR(64) NOT NULL COMMENT '应用标识',
    `secret_hash` VARCHAR(255) NOT NULL COMMENT '密钥 BCrypt 哈希',
    `secret_encrypted` VARCHAR(512) DEFAULT NULL COMMENT '密钥 AES 加密（用于 HMAC 计算）',
    `description` VARCHAR(512) DEFAULT NULL COMMENT '应用描述',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0 停用 / 1 启用',
    `sample_rate` DECIMAL(3,2) NOT NULL DEFAULT 1.00 COMMENT '采样率 0~1',
    `last_heartbeat` DATETIME DEFAULT NULL COMMENT '最近心跳时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_app_key` (`app_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用表';

-- -----------------------------------------------------------
-- 2. 原始 span 表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `spans` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `trace_id` VARCHAR(32) NOT NULL COMMENT '链路 ID',
    `span_id` VARCHAR(16) NOT NULL COMMENT 'span ID',
    `parent_span_id` VARCHAR(16) DEFAULT NULL COMMENT '父 span ID',
    `app_id` BIGINT NOT NULL COMMENT '应用 ID',
    `type` VARCHAR(16) NOT NULL COMMENT 'http / sql / custom',
    `name` VARCHAR(255) NOT NULL COMMENT '接口名 / SQL 摘要',
    `method` VARCHAR(16) DEFAULT NULL COMMENT 'HTTP Method',
    `url` VARCHAR(512) DEFAULT NULL COMMENT '请求 URL',
    `status_code` INT DEFAULT NULL COMMENT 'HTTP 状态码',
    `duration_ms` INT NOT NULL COMMENT '耗时（毫秒）',
    `client_ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端 IP',
    `host` VARCHAR(64) DEFAULT NULL COMMENT '机器标识',
    `error_type` VARCHAR(128) DEFAULT NULL COMMENT '异常类型',
    `error_stack` TEXT DEFAULT NULL COMMENT '堆栈摘要',
    `props` JSON DEFAULT NULL COMMENT '扩展属性',
    `start_time` DATETIME NOT NULL COMMENT '开始时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
    PRIMARY KEY (`id`),
    INDEX `idx_app_time` (`app_id`, `start_time`),
    INDEX `idx_app_name_time` (`app_id`, `name`, `start_time`),
    INDEX `idx_app_status_time` (`app_id`, `status_code`, `start_time`),
    INDEX `idx_trace` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原始 span 表';

-- -----------------------------------------------------------
-- 3. 端点聚合表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `agg_endpoint_stats` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `app_id` BIGINT NOT NULL COMMENT '应用 ID',
    `name` VARCHAR(255) NOT NULL COMMENT '接口名',
    `method` VARCHAR(16) DEFAULT NULL COMMENT 'HTTP Method',
    `window_start` DATETIME NOT NULL COMMENT '5min 窗口起点',
    `call_count` BIGINT NOT NULL DEFAULT 0 COMMENT '调用次数',
    `error_count` BIGINT NOT NULL DEFAULT 0 COMMENT '错误次数',
    `p50_ms` INT NOT NULL DEFAULT 0 COMMENT '中位数',
    `p95_ms` INT NOT NULL DEFAULT 0 COMMENT 'P95',
    `p99_ms` INT NOT NULL DEFAULT 0 COMMENT 'P99',
    `max_ms` INT NOT NULL DEFAULT 0 COMMENT '最大耗时',
    `avg_ms` INT NOT NULL DEFAULT 0 COMMENT '平均耗时',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_endpoint_window` (`app_id`, `name`, `method`, `window_start`),
    INDEX `idx_app_time` (`app_id`, `window_start`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='端点聚合表';

-- -----------------------------------------------------------
-- 4. 错误聚合表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `error_groups` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `app_id` BIGINT NOT NULL COMMENT '应用 ID',
    `fingerprint` VARCHAR(64) NOT NULL COMMENT '堆栈指纹',
    `error_type` VARCHAR(128) DEFAULT NULL COMMENT '异常类型',
    `message` VARCHAR(512) DEFAULT NULL COMMENT '异常信息',
    `stack_summary` TEXT DEFAULT NULL COMMENT '堆栈摘要',
    `first_seen` DATETIME NOT NULL COMMENT '首次出现',
    `last_seen` DATETIME NOT NULL COMMENT '最近出现',
    `count` BIGINT NOT NULL DEFAULT 1 COMMENT '累计次数',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_app_fingerprint` (`app_id`, `fingerprint`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='错误聚合表';

-- -----------------------------------------------------------
-- 5. 告警规则表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `alert_rules` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `app_id` BIGINT DEFAULT NULL COMMENT '应用（NULL 表示全局）',
    `name` VARCHAR(128) NOT NULL COMMENT '规则名',
    `metric` VARCHAR(32) NOT NULL COMMENT 'error_rate / p95 / p99 / qps',
    `operator` VARCHAR(8) NOT NULL COMMENT 'gt / lt / gte / lte',
    `threshold` DECIMAL(10,2) NOT NULL COMMENT '阈值',
    `duration` INT NOT NULL DEFAULT 60 COMMENT '持续时间（秒）',
    `level` VARCHAR(16) NOT NULL DEFAULT 'warning' COMMENT 'warning / critical',
    `channel` VARCHAR(16) NOT NULL DEFAULT 'webhook' COMMENT '告警通道',
    `webhook_url` VARCHAR(512) DEFAULT NULL COMMENT '回调 URL',
    `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_app_enabled` (`app_id`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警规则表';

-- -----------------------------------------------------------
-- 6. 告警事件表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `alert_events` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `rule_id` BIGINT NOT NULL COMMENT '规则 ID',
    `app_id` BIGINT NOT NULL COMMENT '应用 ID',
    `level` VARCHAR(16) NOT NULL COMMENT '告警级别',
    `value` DECIMAL(10,2) DEFAULT NULL COMMENT '触发时指标值',
    `message` VARCHAR(512) DEFAULT NULL COMMENT '告警内容',
    `status` VARCHAR(16) NOT NULL DEFAULT 'firing' COMMENT 'firing / resolved',
    `fired_at` DATETIME NOT NULL COMMENT '触发时间',
    `resolved_at` DATETIME DEFAULT NULL COMMENT '恢复时间',
    PRIMARY KEY (`id`),
    INDEX `idx_rule_status` (`rule_id`, `status`),
    INDEX `idx_app_fired` (`app_id`, `fired_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警事件表';

-- -----------------------------------------------------------
-- 7. 用户表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username` VARCHAR(64) NOT NULL COMMENT '用户名',
    `email` VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    `password_hash` VARCHAR(255) NOT NULL COMMENT 'BCrypt 哈希',
    `role` VARCHAR(16) NOT NULL DEFAULT 'dev' COMMENT 'admin / dev / sre',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0 禁用 / 1 启用',
    `last_login_at` DATETIME DEFAULT NULL COMMENT '最近登录时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- -----------------------------------------------------------
-- 初始化管理员账号
-- 密码: admin123 (BCrypt)
-- -----------------------------------------------------------
INSERT INTO `users` (`username`, `email`, `password_hash`, `role`)
VALUES ('admin', 'admin@apm.local', '$2b$10$Yq2LjBqd0v5si6HRE9CGseyUHoS9Zr1UY/r0pPH1yqlG33wdyGAVO', 'admin')
ON DUPLICATE KEY UPDATE `username` = `username`;
