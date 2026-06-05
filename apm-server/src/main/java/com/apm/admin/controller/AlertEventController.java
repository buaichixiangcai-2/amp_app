package com.apm.admin.controller;

import com.apm.admin.entity.AlertEvent;
import com.apm.admin.mapper.AlertEventMapper;
import com.apm.common.response.R;
import com.apm.common.util.DateTimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 告警历史查询控制器
 */
@RestController
@RequestMapping("/api/admin/alerts")
public class AlertEventController {

    private final AlertEventMapper alertEventMapper;

    public AlertEventController(AlertEventMapper alertEventMapper) {
        this.alertEventMapper = alertEventMapper;
    }

    @GetMapping
    public R<Page<AlertEvent>> list(
            @RequestParam(required = false) Long app_id,
            @RequestParam(required = false) Long rule_id,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long start_time,
            @RequestParam(required = false) Long end_time,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<AlertEvent> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();

        if (app_id != null) wrapper.eq(AlertEvent::getAppId, app_id);
        if (rule_id != null) wrapper.eq(AlertEvent::getRuleId, rule_id);
        if (level != null) wrapper.eq(AlertEvent::getLevel, level);
        if (status != null) wrapper.eq(AlertEvent::getStatus, status);
        if (start_time != null) {
            wrapper.ge(AlertEvent::getFiredAt, DateTimeUtil.fromEpochSecond(start_time));
        }
        if (end_time != null) {
            wrapper.le(AlertEvent::getFiredAt, DateTimeUtil.fromEpochSecond(end_time));
        }

        wrapper.orderByDesc(AlertEvent::getFiredAt);
        return R.ok(alertEventMapper.selectPage(pageParam, wrapper));
    }
}
