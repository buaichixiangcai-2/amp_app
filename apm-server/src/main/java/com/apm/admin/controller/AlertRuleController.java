package com.apm.admin.controller;

import com.apm.admin.entity.AlertRule;
import com.apm.admin.service.AlertRuleService;
import com.apm.common.response.R;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 告警规则管理控制器
 */
@RestController
@RequestMapping("/api/admin/rules")
public class AlertRuleController {

    private final AlertRuleService alertRuleService;

    public AlertRuleController(AlertRuleService alertRuleService) {
        this.alertRuleService = alertRuleService;
    }

    @GetMapping
    public R<Page<AlertRule>> list(
            @RequestParam(required = false) Long app_id,
            @RequestParam(required = false) Integer enabled,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return R.ok(alertRuleService.listRules(app_id, enabled, page, size));
    }

    @PostMapping
    public R<AlertRule> create(@RequestBody Map<String, Object> body) {
        Long appId = body.get("app_id") != null ? Long.parseLong(body.get("app_id").toString()) : null;
        return R.ok(alertRuleService.createRule(
                appId,
                (String) body.get("name"),
                (String) body.get("metric"),
                (String) body.get("operator"),
                new BigDecimal(body.get("threshold").toString()),
                body.get("duration") != null ? Integer.parseInt(body.get("duration").toString()) : 60,
                (String) body.get("level"),
                (String) body.get("channel"),
                (String) body.get("webhook_url")
        ));
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long appId = body.get("app_id") != null ? Long.parseLong(body.get("app_id").toString()) : null;
        BigDecimal threshold = body.get("threshold") != null ?
                new BigDecimal(body.get("threshold").toString()) : null;
        alertRuleService.updateRule(id,
                appId,
                (String) body.get("name"),
                (String) body.get("metric"),
                (String) body.get("operator"),
                threshold,
                body.get("duration") != null ? Integer.parseInt(body.get("duration").toString()) : null,
                (String) body.get("level"),
                (String) body.get("channel"),
                (String) body.get("webhook_url"),
                body.get("enabled") != null ? Integer.parseInt(body.get("enabled").toString()) : null);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        alertRuleService.removeById(id);
        return R.ok();
    }
}
