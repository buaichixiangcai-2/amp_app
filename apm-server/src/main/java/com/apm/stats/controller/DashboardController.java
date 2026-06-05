package com.apm.stats.controller;

import com.apm.admin.entity.App;
import com.apm.admin.entity.ErrorGroup;
import com.apm.admin.mapper.AppMapper;
import com.apm.admin.mapper.ErrorGroupMapper;
import com.apm.stats.service.DashboardService;
import com.apm.stats.service.RealtimeStatsService;
import com.apm.common.response.R;
import com.apm.common.util.DateTimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仪表盘数据接口
 */
@Slf4j
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class DashboardController {

    private final RealtimeStatsService realtimeStatsService;
    private final DashboardService dashboardService;
    private final ErrorGroupMapper errorGroupMapper;
    private final AppMapper appMapper;

    /**
     * 实时统计概览（QPS / 错误率 / 百分位耗时）
     * app_id 可选，不传或传 0 时返回所有应用的汇总
     */
    @GetMapping("/realtime")
    public R<?> getRealtime(
            @RequestParam(defaultValue = "0") int app_id,
            @RequestParam(defaultValue = "60s") String window) {
        try {
            Map<String, Object> stats = realtimeStatsService.getRealtimeStats(app_id, window);
            return R.ok(stats);
        } catch (Exception e) {
            log.error("获取实时统计失败", e);
            return R.fail(4001, "internal server error");
        }
    }

    /**
     * 百分位耗时（P50/P95/P99）
     * app_id 可选，不传或传 0 时返回所有应用的汇总
     */
    @GetMapping("/percentiles")
    public R<?> getPercentiles(
            @RequestParam(defaultValue = "0") int app_id,
            @RequestParam(defaultValue = "60s") String window) {
        try {
            Map<String, Object> stats = realtimeStatsService.getPercentiles(app_id, window);
            return R.ok(stats);
        } catch (Exception e) {
            log.error("获取百分位统计失败", e);
            return R.fail(4001, "internal server error");
        }
    }

    /**
     * 趋势数据（QPS / 错误率 / 耗时分位数按时间分桶）
     * app_id 可选，不传或传 0 时查询所有应用的汇总趋势
     */
    @GetMapping("/trend")
    public R<?> getTrend(
            @RequestParam(required = false, defaultValue = "0") Long app_id,
            @RequestParam Long start_time,
            @RequestParam Long end_time) {
        try {
            LocalDateTime start = DateTimeUtil.fromEpochSecond(start_time);
            LocalDateTime end = DateTimeUtil.fromEpochSecond(end_time);
            List<Map<String, Object>> trend = dashboardService.getTrend(app_id, start, end);
            return R.ok(trend);
        } catch (Exception e) {
            log.error("获取趋势数据失败", e);
            return R.fail(4001, "internal server error");
        }
    }

    /**
     * Top 错误类型
     * app_id 可选，不传或传 0 时返回所有应用的汇总
     */
    @GetMapping("/errors/top")
    public R<?> getTopErrors(
            @RequestParam(defaultValue = "0") int app_id,
            @RequestParam(defaultValue = "5") int limit) {
        try {
            List<Map<String, Object>> errors = realtimeStatsService.getTopErrors(app_id, limit);
            return R.ok(errors);
        } catch (Exception e) {
            log.error("获取 Top 错误失败", e);
            return R.fail(4001, "internal server error");
        }
    }

    /**
     * Top 慢接口
     * app_id 可选，不传或传 0 时返回所有应用的汇总
     */
    @GetMapping("/endpoints/top")
    public R<?> getTopSlowEndpoints(
            @RequestParam(required = false, defaultValue = "0") Long app_id,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            List<Map<String, Object>> endpoints = realtimeStatsService.getTopSlowEndpoints(
                    app_id != null ? app_id.intValue() : 0, limit);
            return R.ok(endpoints);
        } catch (Exception e) {
            log.error("获取 Top 慢接口失败", e);
            return R.fail(4001, "internal server error");
        }
    }

    /**
     * 错误分组列表
     * app_id 可选，不传时返回所有应用的错误
     */
    @GetMapping("/errors/groups")
    public R<?> getErrorGroups(
            @RequestParam(required = false) Long app_id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            Page<ErrorGroup> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<ErrorGroup> wrapper = new LambdaQueryWrapper<>();
            if (app_id != null && app_id > 0) {
                wrapper.eq(ErrorGroup::getAppId, app_id);
            }
            wrapper.orderByDesc(ErrorGroup::getLastSeen);

            Page<ErrorGroup> result = errorGroupMapper.selectPage(pageParam, wrapper);

            // 转换为前端需要的格式
            Map<String, Object> data = new HashMap<>();
            data.put("records", result.getRecords());
            data.put("total", result.getTotal());
            data.put("current", result.getCurrent());
            data.put("size", result.getSize());
            return R.ok(data);
        } catch (Exception e) {
            log.error("获取错误分组列表失败", e);
            return R.fail(4001, "internal server error");
        }
    }

    /**
     * 应用拓扑数据
     * 基于应用和接口的调用关系生成拓扑图
     */
    @GetMapping("/topology")
    public R<?> getTopology() {
        try {
            // 获取所有应用
            List<App> apps = appMapper.selectList(new LambdaQueryWrapper<App>().eq(App::getStatus, 1));

            // 获取 Top 接口作为节点
            List<Map<String, Object>> topEndpoints = realtimeStatsService.getTopSlowEndpoints(0, 20);

            List<Map<String, Object>> nodes = new ArrayList<>();
            List<Map<String, Object>> edges = new ArrayList<>();

            // 添加应用节点
            for (App app : apps) {
                Map<String, Object> node = new HashMap<>();
                node.put("id", "app_" + app.getId());
                node.put("name", app.getName());
                node.put("type", "app");

                // 获取应用的实时统计
                Map<String, Object> stats = realtimeStatsService.getRealtimeStats(app.getId().intValue(), "60s");
                node.put("qps", stats.get("qps"));
                node.put("error_rate", stats.get("error_rate"));
                nodes.add(node);
            }

            // 添加接口节点
            Set<String> addedEndpoints = new HashSet<>();
            for (Map<String, Object> endpoint : topEndpoints) {
                String name = (String) endpoint.get("name");
                if (name != null && !addedEndpoints.contains(name)) {
                    Map<String, Object> node = new HashMap<>();
                    node.put("id", "endpoint_" + name.hashCode());
                    node.put("name", name);
                    node.put("type", "endpoint");
                    node.put("qps", endpoint.get("call_count"));
                    nodes.add(node);
                    addedEndpoints.add(name);

                    // 添加应用到接口的边（假设所有接口属于第一个应用）
                    if (!apps.isEmpty()) {
                        Map<String, Object> edge = new HashMap<>();
                        edge.put("source", "app_" + apps.get(0).getId());
                        edge.put("target", "endpoint_" + name.hashCode());
                        edge.put("qps", endpoint.get("call_count"));
                        edges.add(edge);
                    }
                }
            }

            Map<String, Object> topology = new HashMap<>();
            topology.put("nodes", nodes);
            topology.put("edges", edges);
            return R.ok(topology);
        } catch (Exception e) {
            log.error("获取拓扑数据失败", e);
            return R.fail(4001, "internal server error");
        }
    }
}
