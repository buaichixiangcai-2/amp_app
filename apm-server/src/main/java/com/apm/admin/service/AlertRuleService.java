package com.apm.admin.service;

import com.apm.admin.entity.AlertRule;
import com.apm.admin.mapper.AlertRuleMapper;
import com.apm.common.constant.ErrorCode;
import com.apm.common.exception.BusinessException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 告警规则服务
 */
@Slf4j
@Service
public class AlertRuleService extends ServiceImpl<AlertRuleMapper, AlertRule> {

    /**
     * 分页查询规则
     */
    public Page<AlertRule> listRules(Long appId, Integer enabled, int page, int size) {
        Page<AlertRule> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<AlertRule> wrapper = new LambdaQueryWrapper<>();

        if (appId != null) {
            wrapper.eq(AlertRule::getAppId, appId);
        }
        if (enabled != null) {
            wrapper.eq(AlertRule::getEnabled, enabled);
        }
        wrapper.orderByDesc(AlertRule::getCreatedAt);
        return page(pageParam, wrapper);
    }

    /**
     * 创建规则
     */
    public AlertRule createRule(Long appId, String name, String metric, String operator,
                                BigDecimal threshold, Integer duration, String level,
                                String channel, String webhookUrl) {
        AlertRule rule = new AlertRule();
        rule.setAppId(appId);
        rule.setName(name);
        rule.setMetric(metric);
        rule.setOperator(operator);
        rule.setThreshold(threshold);
        rule.setDuration(duration != null ? duration : 60);
        rule.setLevel(level);
        rule.setChannel(channel);
        rule.setWebhookUrl(webhookUrl);
        rule.setEnabled(1);
        rule.setCreatedAt(LocalDateTime.now());
        save(rule);
        return rule;
    }

    /**
     * 更新规则
     */
    public void updateRule(Long id, Long appId, String name, String metric, String operator,
                           BigDecimal threshold, Integer duration, String level,
                           String channel, String webhookUrl, Integer enabled) {
        AlertRule rule = getById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.APP_NOT_FOUND);
        }
        if (name != null) rule.setName(name);
        if (appId != null) rule.setAppId(appId);
        if (metric != null) rule.setMetric(metric);
        if (operator != null) rule.setOperator(operator);
        if (threshold != null) rule.setThreshold(threshold);
        if (duration != null) rule.setDuration(duration);
        if (level != null) rule.setLevel(level);
        if (channel != null) rule.setChannel(channel);
        if (webhookUrl != null) rule.setWebhookUrl(webhookUrl);
        if (enabled != null) rule.setEnabled(enabled);
        rule.setUpdatedAt(LocalDateTime.now());
        updateById(rule);
    }

    /**
     * 获取所有启用的规则
     */
    public List<AlertRule> getEnabledRules() {
        LambdaQueryWrapper<AlertRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertRule::getEnabled, 1);
        return list(wrapper);
    }
}
