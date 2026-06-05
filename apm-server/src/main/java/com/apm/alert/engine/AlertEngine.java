package com.apm.alert.engine;

import com.apm.admin.entity.AlertEvent;
import com.apm.admin.entity.AlertRule;
import com.apm.admin.mapper.AlertEventMapper;
import com.apm.admin.service.AlertRuleService;
import com.apm.alert.channel.WebhookChannel;
import com.apm.stats.service.RealtimeStatsService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 告警引擎：周期性评估规则，触发/恢复告警
 */
@Slf4j
@Component
public class AlertEngine {

    private final AlertRuleService alertRuleService;
    private final AlertEventMapper alertEventMapper;
    private final RealtimeStatsService realtimeStatsService;
    private final WebhookChannel webhookChannel;

    public AlertEngine(AlertRuleService alertRuleService,
                       AlertEventMapper alertEventMapper,
                       RealtimeStatsService realtimeStatsService,
                       WebhookChannel webhookChannel) {
        this.alertRuleService = alertRuleService;
        this.alertEventMapper = alertEventMapper;
        this.realtimeStatsService = realtimeStatsService;
        this.webhookChannel = webhookChannel;
    }

    /**
     * 定时评估告警规则（每 10 秒）
     */
    @Scheduled(fixedDelayString = "${apm.alert.check-interval:10000}")
    public void evaluateRules() {
        List<AlertRule> rules = alertRuleService.getEnabledRules();

        for (AlertRule rule : rules) {
            try {
                evaluateSingleRule(rule);
            } catch (Exception e) {
                log.error("评估告警规则异常, ruleId={}", rule.getId(), e);
            }
        }
    }

    private void evaluateSingleRule(AlertRule rule) {
        Long appId = rule.getAppId() != null ? rule.getAppId() : 0L;

        // 获取当前指标值
        BigDecimal currentValue = getMetricValue(appId, rule.getMetric());
        if (currentValue == null) return;

        // 判断是否触发
        boolean triggered = isTriggered(rule.getOperator(), currentValue, rule.getThreshold());

        if (triggered) {
            // 检查抑制（5 分钟内同规则不重复触发）
            if (isSuppressed(rule.getId())) {
                return;
            }

            // 触发告警
            String message = buildAlertMessage(rule, currentValue);
            fireAlert(rule, appId, currentValue, message);
        } else {
            // 检查是否需要恢复
            resolveAlert(rule.getId());
        }
    }

    /**
     * 获取指标值
     */
    private BigDecimal getMetricValue(Long appId, String metric) {
        String window = "60s"; // 默认 60 秒窗口
        int id = (appId != null) ? appId.intValue() : 0;
        Map<String, Object> stats = realtimeStatsService.getRealtimeStats(id, window);

        switch (metric) {
            case "error_rate":
                Object errorRate = stats.get("error_rate");
                return errorRate != null ? new BigDecimal(errorRate.toString()) : null;
            case "p95":
                Object p95 = stats.get("p95_ms");
                return p95 != null ? new BigDecimal(p95.toString()) : null;
            case "p99":
                Object p99 = stats.get("p99_ms");
                return p99 != null ? new BigDecimal(p99.toString()) : null;
            case "p50":
                Object p50 = stats.get("p50_ms");
                return p50 != null ? new BigDecimal(p50.toString()) : null;
            case "qps":
                Object qps = stats.get("qps");
                return qps != null ? new BigDecimal(qps.toString()) : null;
            default:
                return null;
        }
    }

    private boolean isTriggered(String operator, BigDecimal current, BigDecimal threshold) {
        switch (operator) {
            case "gt": return current.compareTo(threshold) > 0;
            case "lt": return current.compareTo(threshold) < 0;
            case "gte": return current.compareTo(threshold) >= 0;
            case "lte": return current.compareTo(threshold) <= 0;
            default: return false;
        }
    }

    /**
     * 检查告警抑制（5 分钟内同规则不重复触发）
     */
    private boolean isSuppressed(Long ruleId) {
        LocalDateTime fiveMinAgo = LocalDateTime.now().minusMinutes(5);
        // 查询最近 5 分钟内是否有 firing 状态的事件
        LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertEvent::getRuleId, ruleId)
                .eq(AlertEvent::getStatus, "firing")
                .ge(AlertEvent::getFiredAt, fiveMinAgo)
                .last("LIMIT 1");
        return alertEventMapper.selectCount(wrapper) > 0;
    }

    private String buildAlertMessage(AlertRule rule, BigDecimal value) {
        return String.format("%s %s %s %s (当前值: %s, 阈值: %s)",
                rule.getAppId() != null ? "应用[" + rule.getAppId() + "]" : "全局",
                rule.getMetric(),
                rule.getOperator(),
                rule.getThreshold(),
                value,
                rule.getThreshold());
    }

    private void fireAlert(AlertRule rule, Long appId, BigDecimal value, String message) {
        // 创建告警事件
        AlertEvent event = new AlertEvent();
        event.setRuleId(rule.getId());
        event.setAppId(appId);
        event.setLevel(rule.getLevel());
        event.setValue(value);
        event.setMessage(message);
        event.setStatus("firing");
        event.setFiredAt(LocalDateTime.now());
        alertEventMapper.insert(event);

        // 推送 Webhook
        if ("webhook".equals(rule.getChannel()) && rule.getWebhookUrl() != null) {
            webhookChannel.send(rule.getWebhookUrl(), rule.getLevel(), message);
        }

        log.warn("告警触发: {}", message);
    }

    private void resolveAlert(Long ruleId) {
        // 查找最近的 firing 事件，标记为 resolved
        LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertEvent::getRuleId, ruleId)
                .eq(AlertEvent::getStatus, "firing")
                .orderByDesc(AlertEvent::getFiredAt)
                .last("LIMIT 1");
        AlertEvent latestFiring = alertEventMapper.selectOne(wrapper);
        if (latestFiring != null) {
            latestFiring.setStatus("resolved");
            latestFiring.setResolvedAt(LocalDateTime.now());
            alertEventMapper.updateById(latestFiring);
            log.info("告警已恢复: ruleId={}, eventId={}", ruleId, latestFiring.getId());
        }
    }
}
