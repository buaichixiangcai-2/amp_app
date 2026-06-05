package com.apm.stats.service;

import com.apm.common.util.MathUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Redis 实时统计聚合服务
 * 每秒从 bucket 聚合到 app 级别的统计数据
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealtimeAggregationService {

    private final StringRedisTemplate redisTemplate;

    /**
     * 每秒聚合一次实时统计
     */
    @Scheduled(fixedRate = 1000)
    public void aggregateRealtimeStats() {
        try {
            // 获取所有 app 的 bucket keys
            long currentSecond = System.currentTimeMillis() / 1000;
            long lastSecond = currentSecond - 1;

            // 扫描上一秒的 bucket keys
            Set<String> bucketKeys = redisTemplate.keys("apm:rt:bucket:*:" + lastSecond);
            if (bucketKeys == null || bucketKeys.isEmpty()) {
                return;
            }

            // 按 appId 分组
            Map<Long, List<String>> appBuckets = new HashMap<>();
            for (String key : bucketKeys) {
                // key format: apm:rt:bucket:{appId}:{second}
                String[] parts = key.split(":");
                if (parts.length >= 4) {
                    try {
                        Long appId = Long.parseLong(parts[3]);
                        appBuckets.computeIfAbsent(appId, k -> new ArrayList<>()).add(key);
                    } catch (NumberFormatException e) {
                        // skip
                    }
                }
            }

            // 为每个 app 聚合统计
            for (Map.Entry<Long, List<String>> entry : appBuckets.entrySet()) {
                Long appId = entry.getKey();
                aggregateForApp(appId);
            }

        } catch (Exception e) {
            log.warn("实时统计聚合失败", e);
        }
    }

    /**
     * 为指定 app 聚合最近 60 秒的统计数据
     */
    private void aggregateForApp(Long appId) {
        long now = System.currentTimeMillis() / 1000;
        long windowStart = now - 60;

        // 统计最近 60 秒的总数和错误数
        long totalCount = 0;
        long errorCount = 0;

        for (long sec = windowStart; sec <= now; sec++) {
            String bucketKey = "apm:rt:bucket:" + appId + ":" + sec;
            Map<Object, Object> bucket = redisTemplate.opsForHash().entries(bucketKey);

            if (!bucket.isEmpty()) {
                totalCount += getLong(bucket, "total");
                errorCount += getLong(bucket, "error");
            }
        }

        // 计算 QPS 和错误率
        double qps = totalCount / 60.0;
        double errorRate = totalCount > 0 ? (double) errorCount / totalCount : 0.0;

        // 获取百分位数（从 duration sorted set）
        String durationKey = "apm:rt:duration:" + appId;
        Set<String> durations = redisTemplate.opsForZSet().range(durationKey, 0, -1);

        int p50 = 0, p95 = 0, p99 = 0;
        if (durations != null && !durations.isEmpty()) {
            List<Integer> sorted = durations.stream()
                    .map(Integer::parseInt)
                    .sorted()
                    .toList();

            p50 = MathUtil.percentile(sorted, 0.50);
            p95 = MathUtil.percentile(sorted, 0.95);
            p99 = MathUtil.percentile(sorted, 0.99);
        }

        // 写入 app 级别的统计
        String statsKey = "apm:rt:app:" + appId + ":60s";
        Map<String, String> stats = new HashMap<>();
        stats.put("qps", String.valueOf(qps));
        stats.put("error_rate", String.valueOf(errorRate));
        stats.put("total_count", String.valueOf(totalCount));
        stats.put("error_count", String.valueOf(errorCount));
        stats.put("p50_ms", String.valueOf(p50));
        stats.put("p95_ms", String.valueOf(p95));
        stats.put("p99_ms", String.valueOf(p99));

        redisTemplate.opsForHash().putAll(statsKey, stats);
        redisTemplate.expire(statsKey, 70, java.util.concurrent.TimeUnit.SECONDS);

        // 更新慢接口 Top
        updateTopEndpoints(appId);

        // 更新错误类型 Top
        updateTopErrors(appId);
    }

    /**
     * 更新 Top 慢接口
     */
    private void updateTopEndpoints(Long appId) {
        String slowKey = "apm:rt:slow:" + appId;
        String endpointsKey = "apm:rt:endpoints:app:" + appId;

        // 从 slow sorted set 获取 Top 10
        Set<String> topEndpoints = redisTemplate.opsForZSet().reverseRange(slowKey, 0, 9);
        if (topEndpoints != null) {
            // 清空旧数据
            redisTemplate.delete(endpointsKey);

            for (String endpoint : topEndpoints) {
                Double score = redisTemplate.opsForZSet().score(slowKey, endpoint);
                if (score != null) {
                    redisTemplate.opsForZSet().add(endpointsKey, endpoint, score);

                    // 写入单个 endpoint 的统计
                    String endpointStatsKey = "apm:rt:endpoint:" + appId + ":" + endpoint;
                    Map<String, String> stats = new HashMap<>();
                    stats.put("p95_ms", String.valueOf(score.intValue()));
                    stats.put("count", "1"); // 简化处理
                    redisTemplate.opsForHash().putAll(endpointStatsKey, stats);
                    redisTemplate.expire(endpointStatsKey, 310, java.util.concurrent.TimeUnit.SECONDS);
                }
            }

            redisTemplate.expire(endpointsKey, 310, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    /**
     * 更新 Top 错误类型
     */
    private void updateTopErrors(Long appId) {
        String errorsKey = "apm:rt:errors:app:" + appId;

        // 扫描 error:* keys
        Set<String> errorKeys = redisTemplate.keys("apm:rt:error:" + appId + ":*");
        if (errorKeys != null && !errorKeys.isEmpty()) {
            // 清空旧数据
            redisTemplate.delete(errorsKey);

            for (String errorKey : errorKeys) {
                // key format: apm:rt:error:{appId}:{errorType}
                String errorType = errorKey.substring(("apm:rt:error:" + appId + ":").length());
                String countStr = redisTemplate.opsForValue().get(errorKey);
                if (countStr != null) {
                    try {
                        double count = Double.parseDouble(countStr);
                        redisTemplate.opsForZSet().add(errorsKey, errorType, count);
                    } catch (NumberFormatException e) {
                        // skip
                    }
                }
            }

            redisTemplate.expire(errorsKey, 310, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    private long getLong(Map<Object, Object> data, String key) {
        Object val = data.get(key);
        if (val == null) return 0;
        try {
            return Long.parseLong(val.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
