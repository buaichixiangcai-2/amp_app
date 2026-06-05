package com.apm.stats.service;

import com.apm.admin.entity.AggEndpointStats;
import com.apm.admin.entity.ErrorGroup;
import com.apm.admin.entity.Span;
import com.apm.admin.mapper.AggEndpointStatsMapper;
import com.apm.admin.mapper.ErrorGroupMapper;
import com.apm.admin.mapper.SpanMapper;
import com.apm.common.util.KeyGenerator;
import com.apm.common.util.MathUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 离线聚合服务
 * 每 5 分钟聚合原始 span 到 agg_endpoint_stats 表
 */
@Slf4j
@Service
public class AggregationService {

    private final SpanMapper spanMapper;
    private final AggEndpointStatsMapper aggMapper;
    private final ErrorGroupMapper errorGroupMapper;

    public AggregationService(SpanMapper spanMapper,
                               AggEndpointStatsMapper aggMapper,
                               ErrorGroupMapper errorGroupMapper) {
        this.spanMapper = spanMapper;
        this.aggMapper = aggMapper;
        this.errorGroupMapper = errorGroupMapper;
    }

    /**
     * 定时聚合任务：每 5 分钟执行
     */
    @Scheduled(fixedDelayString = "${apm.aggregation.interval:300000}")
    public void aggregate() {
        log.info("开始执行离线聚合任务...");

        LocalDateTime now = LocalDateTime.now();
        // 聚合最近 5~10 分钟前的数据（避免数据未完全到达）
        LocalDateTime windowEnd = now.minusMinutes(5);
        LocalDateTime windowStart = windowEnd.minusMinutes(5);

        // 查询待聚合的 span
        LambdaQueryWrapper<Span> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(Span::getStartTime, windowStart)
                .lt(Span::getStartTime, windowEnd);

        List<Span> spans = spanMapper.selectList(wrapper);
        if (spans.isEmpty()) {
            log.info("无待聚合数据");
            return;
        }

        // 按 app_id + name + method 分组
        Map<String, List<Span>> groups = spans.stream()
                .collect(Collectors.groupingBy(s ->
                        s.getAppId() + ":" + s.getName() + ":" + (s.getMethod() != null ? s.getMethod() : "")));

        // 计算 5 分钟窗口起点
        LocalDateTime window = windowStart.truncatedTo(ChronoUnit.MINUTES);
        int minute = window.getMinute();
        window = window.withMinute(minute - minute % 5).withSecond(0).withNano(0);

        for (Map.Entry<String, List<Span>> entry : groups.entrySet()) {
            String[] parts = entry.getKey().split(":", 3);
            Long appId = Long.parseLong(parts[0]);
            String name = parts[1];
            String method = parts.length > 2 ? parts[2] : null;
            List<Span> groupSpans = entry.getValue();

            // 计算统计指标
            long callCount = groupSpans.size();
            long errorCount = groupSpans.stream()
                    .filter(s -> (s.getStatusCode() != null && s.getStatusCode() >= 400)
                            || s.getErrorType() != null)
                    .count();

            List<Integer> durations = groupSpans.stream()
                    .map(Span::getDurationMs)
                    .sorted()
                    .collect(Collectors.toList());

            int p50 = MathUtil.percentile(durations, 0.50);
            int p95 = MathUtil.percentile(durations, 0.95);
            int p99 = MathUtil.percentile(durations, 0.99);
            int maxMs = durations.isEmpty() ? 0 : durations.get(durations.size() - 1);
            int avgMs = (int) durations.stream().mapToInt(Integer::intValue).average().orElse(0);

            // UPSERT 到聚合表
            AggEndpointStats stats = new AggEndpointStats();
            stats.setAppId(appId);
            stats.setName(name);
            stats.setMethod(method);
            stats.setWindowStart(window);
            stats.setCallCount(callCount);
            stats.setErrorCount(errorCount);
            stats.setP50Ms(p50);
            stats.setP95Ms(p95);
            stats.setP99Ms(p99);
            stats.setMaxMs(maxMs);
            stats.setAvgMs(avgMs);

            // 查找是否已存在
            LambdaQueryWrapper<AggEndpointStats> existWrapper = new LambdaQueryWrapper<>();
            existWrapper.eq(AggEndpointStats::getAppId, appId)
                    .eq(AggEndpointStats::getName, name)
                    .eq(AggEndpointStats::getWindowStart, window);
            AggEndpointStats existing = aggMapper.selectOne(existWrapper);

            if (existing != null) {
                stats.setId(existing.getId());
                aggMapper.updateById(stats);
            } else {
                aggMapper.insert(stats);
            }
        }

        // 聚合错误分组
        aggregateErrors(spans);

        log.info("聚合完成，处理 {} 条 span，{} 个分组", spans.size(), groups.size());
    }

    /**
     * 聚合错误信息到 error_groups
     */
    private void aggregateErrors(List<Span> spans) {
        List<Span> errorSpans = spans.stream()
                .filter(s -> s.getErrorType() != null)
                .collect(Collectors.toList());

        for (Span span : errorSpans) {
            String fingerprint = KeyGenerator.fingerprint(
                    span.getErrorType() + ":" + (span.getErrorStack() != null ? span.getErrorStack().substring(0, Math.min(200, span.getErrorStack().length())) : ""));

            LambdaQueryWrapper<ErrorGroup> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ErrorGroup::getAppId, span.getAppId())
                    .eq(ErrorGroup::getFingerprint, fingerprint);
            ErrorGroup existing = errorGroupMapper.selectOne(wrapper);

            if (existing != null) {
                existing.setCount(existing.getCount() + 1);
                existing.setLastSeen(span.getStartTime());
                errorGroupMapper.updateById(existing);
            } else {
                ErrorGroup group = new ErrorGroup();
                group.setAppId(span.getAppId());
                group.setFingerprint(fingerprint);
                group.setErrorType(span.getErrorType());
                group.setMessage(span.getName());
                group.setStackSummary(span.getErrorStack() != null ?
                        span.getErrorStack().substring(0, Math.min(500, span.getErrorStack().length())) : "");
                group.setFirstSeen(span.getStartTime());
                group.setLastSeen(span.getStartTime());
                group.setCount(1L);
                errorGroupMapper.insert(group);
            }
        }
    }
}
