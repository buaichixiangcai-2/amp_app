package com.apm.stats.service;

import com.apm.admin.entity.AggEndpointStats;
import com.apm.admin.mapper.AggEndpointStatsMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仪表盘数据聚合服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RealtimeStatsService realtimeStatsService;
    private final AggEndpointStatsMapper aggEndpointStatsMapper;

    /**
     * 获取实时仪表盘数据（WebSocket 使用）
     * app_id 可以为 null，表示全局汇总
     */
    public Map<String, Object> getRealtimeDashboard(String appId, String window) {
        int id = (appId != null && !appId.isEmpty()) ? Integer.parseInt(appId) : 0;
        Map<String, Object> stats = realtimeStatsService.getRealtimeStats(id, window);

        // 添加 Top 慢接口
        List<Map<String, Object>> topSlow = realtimeStatsService.getTopSlowEndpoints(id, 5);
        stats.put("top_slow", topSlow);

        // 添加 Top 错误
        List<Map<String, Object>> topError = realtimeStatsService.getTopErrors(id, 5);
        stats.put("top_error", topError);

        return stats;
    }

    /**
     * 趋势数据（从 agg_endpoint_stats 表查询）
     * appId = 0 或 null 时查询所有应用的汇总
     */
    public List<Map<String, Object>> getTrend(Long appId, LocalDateTime start, LocalDateTime end) {
        List<AggEndpointStats> stats;

        if (appId == null || appId == 0) {
            // 查询所有应用
            stats = aggEndpointStatsMapper.selectList(
                    new LambdaQueryWrapper<AggEndpointStats>()
                            .ge(AggEndpointStats::getWindowStart, start)
                            .le(AggEndpointStats::getWindowStart, end)
                            .orderByAsc(AggEndpointStats::getWindowStart)
            );
        } else {
            // 查询特定应用
            stats = aggEndpointStatsMapper.selectList(
                    new LambdaQueryWrapper<AggEndpointStats>()
                            .eq(AggEndpointStats::getAppId, appId)
                            .ge(AggEndpointStats::getWindowStart, start)
                            .le(AggEndpointStats::getWindowStart, end)
                            .orderByAsc(AggEndpointStats::getWindowStart)
            );
        }

        // 按时间窗口分组聚合
        Map<LocalDateTime, List<AggEndpointStats>> grouped = stats.stream()
                .collect(Collectors.groupingBy(AggEndpointStats::getWindowStart, TreeMap::new, Collectors.toList()));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<LocalDateTime, List<AggEndpointStats>> entry : grouped.entrySet()) {
            List<AggEndpointStats> windowStats = entry.getValue();
            Map<String, Object> vo = new HashMap<>();
            vo.put("time", entry.getKey().atZone(ZoneId.systemDefault()).toEpochSecond());

            // 汇总该时间窗口的所有接口
            long totalCalls = windowStats.stream().mapToLong(AggEndpointStats::getCallCount).sum();
            long totalErrors = windowStats.stream().mapToLong(AggEndpointStats::getErrorCount).sum();
            int p50 = (int) windowStats.stream().mapToInt(AggEndpointStats::getP50Ms).average().orElse(0);
            int p95 = (int) windowStats.stream().mapToInt(AggEndpointStats::getP95Ms).average().orElse(0);
            int p99 = (int) windowStats.stream().mapToInt(AggEndpointStats::getP99Ms).average().orElse(0);

            vo.put("qps", totalCalls / 60.0);  // 假设窗口是 1 分钟
            vo.put("error_rate", totalCalls > 0 ? (double) totalErrors / totalCalls : 0.0);
            vo.put("p50_ms", p50);
            vo.put("p95_ms", p95);
            vo.put("p99_ms", p99);

            result.add(vo);
        }

        return result;
    }
}
