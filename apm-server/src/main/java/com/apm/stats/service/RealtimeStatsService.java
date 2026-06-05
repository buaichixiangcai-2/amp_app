package com.apm.stats.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 实时统计服务 - 从 Redis 读取滑动窗口数据
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealtimeStatsService {

    private final StringRedisTemplate redisTemplate;

    /**
     * 获取实时统计概览
     * appId = 0 时查询所有应用的汇总
     */
    public Map<String, Object> getRealtimeStats(int appId, String window) {
        if (appId == 0) {
            return getGlobalRealtimeStats(window);
        }

        String key = "apm:rt:app:" + appId + ":" + window;
        Map<Object, Object> data = redisTemplate.opsForHash().entries(key);

        if (data.isEmpty()) {
            return createEmptyStats();
        }

        Map<String, Object> vo = new HashMap<>();
        vo.put("qps", getDouble(data, "qps"));
        vo.put("error_rate", getDouble(data, "error_rate"));
        vo.put("p50_ms", getInt(data, "p50_ms"));
        vo.put("p95_ms", getInt(data, "p95_ms"));
        vo.put("p99_ms", getInt(data, "p99_ms"));
        vo.put("total_count", getInt(data, "total_count"));
        vo.put("error_count", getInt(data, "error_count"));
        return vo;
    }

    /**
     * 获取全局实时统计（聚合所有应用）
     */
    private Map<String, Object> getGlobalRealtimeStats(String window) {
        Set<String> keys = redisTemplate.keys("apm:rt:app:*:" + window);
        if (keys == null || keys.isEmpty()) {
            return createEmptyStats();
        }

        double totalQps = 0;
        int totalCount = 0;
        int errorCount = 0;
        int p50Sum = 0, p95Sum = 0, p99Sum = 0;
        int appCount = 0;

        for (String key : keys) {
            Map<Object, Object> data = redisTemplate.opsForHash().entries(key);
            if (!data.isEmpty()) {
                totalQps += getDouble(data, "qps");
                totalCount += getInt(data, "total_count");
                errorCount += getInt(data, "error_count");
                p50Sum += getInt(data, "p50_ms");
                p95Sum += getInt(data, "p95_ms");
                p99Sum += getInt(data, "p99_ms");
                appCount++;
            }
        }

        Map<String, Object> vo = new HashMap<>();
        vo.put("qps", totalQps);
        vo.put("total_count", totalCount);
        vo.put("error_count", errorCount);
        vo.put("error_rate", totalCount > 0 ? (double) errorCount / totalCount : 0.0);
        vo.put("p50_ms", appCount > 0 ? p50Sum / appCount : 0);
        vo.put("p95_ms", appCount > 0 ? p95Sum / appCount : 0);
        vo.put("p99_ms", appCount > 0 ? p99Sum / appCount : 0);
        return vo;
    }

    private Map<String, Object> createEmptyStats() {
        Map<String, Object> vo = new HashMap<>();
        vo.put("qps", 0.0);
        vo.put("error_rate", 0.0);
        vo.put("p50_ms", 0);
        vo.put("p95_ms", 0);
        vo.put("p99_ms", 0);
        vo.put("total_count", 0);
        vo.put("error_count", 0);
        return vo;
    }

    /**
     * 获取百分位统计
     */
    public Map<String, Object> getPercentiles(int appId, String window) {
        return getRealtimeStats(appId, window);
    }

    /**
     * 获取 Top 慢接口
     * appId = 0 时查询所有应用
     */
    public List<Map<String, Object>> getTopSlowEndpoints(int appId, int limit) {
        if (appId == 0) {
            return getGlobalTopSlowEndpoints(limit);
        }

        String key = "apm:rt:endpoints:app:" + appId;
        Set<String> endpointKeys = redisTemplate.opsForZSet().reverseRange(key, 0, limit - 1);
        if (endpointKeys == null || endpointKeys.isEmpty()) {
            return Collections.emptyList();
        }

        return endpointKeys.stream()
                .map(endpoint -> {
                    String statsKey = "apm:rt:endpoint:" + appId + ":" + endpoint;
                    Map<Object, Object> data = redisTemplate.opsForHash().entries(statsKey);
                    Map<String, Object> vo = new HashMap<>();
                    vo.put("name", endpoint);
                    vo.put("p95_ms", getInt(data, "p95_ms"));
                    vo.put("call_count", getInt(data, "count"));
                    return vo;
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取全局 Top 慢接口
     */
    private List<Map<String, Object>> getGlobalTopSlowEndpoints(int limit) {
        Set<String> appKeys = redisTemplate.keys("apm:rt:endpoints:app:*");
        if (appKeys == null || appKeys.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Map<String, Object>> endpointMap = new HashMap<>();

        for (String appKey : appKeys) {
            // 提取 appId: apm:rt:endpoints:app:4 -> 4
            String appId = appKey.replace("apm:rt:endpoints:app:", "");
            Set<String> endpoints = redisTemplate.opsForZSet().reverseRange(appKey, 0, 50);
            if (endpoints != null) {
                for (String endpoint : endpoints) {
                    if (!endpointMap.containsKey(endpoint)) {
                        // 正确的 key 格式: apm:rt:endpoint:{appId}:{endpoint}
                        String statsKey = "apm:rt:endpoint:" + appId + ":" + endpoint;
                        Map<Object, Object> data = redisTemplate.opsForHash().entries(statsKey);
                        Map<String, Object> vo = new HashMap<>();
                        vo.put("name", endpoint);
                        vo.put("p95_ms", getInt(data, "p95_ms"));
                        vo.put("call_count", getInt(data, "count"));
                        endpointMap.put(endpoint, vo);
                    }
                }
            }
        }

        return endpointMap.values().stream()
                .sorted((m1, m2) -> Integer.compare((int) m2.get("p95_ms"), (int) m1.get("p95_ms")))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 获取 Top 错误类型
     * appId = 0 时查询所有应用
     */
    public List<Map<String, Object>> getTopErrors(int appId, int limit) {
        if (appId == 0) {
            return getGlobalTopErrors(limit);
        }

        String key = "apm:rt:errors:app:" + appId;
        Set<String> errorTypes = redisTemplate.opsForZSet().reverseRange(key, 0, limit - 1);
        if (errorTypes == null || errorTypes.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (String errorType : errorTypes) {
            Double count = redisTemplate.opsForZSet().score(key, errorType);
            Map<String, Object> item = new HashMap<>();
            item.put("error_type", errorType);
            item.put("count", count != null ? count.intValue() : 0);
            result.add(item);
        }
        return result;
    }

    /**
     * 获取全局 Top 错误类型
     */
    private List<Map<String, Object>> getGlobalTopErrors(int limit) {
        Set<String> appKeys = redisTemplate.keys("apm:rt:errors:app:*");
        if (appKeys == null || appKeys.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, Integer> errorCountMap = new HashMap<>();

        for (String appKey : appKeys) {
            Set<String> errorTypes = redisTemplate.opsForZSet().reverseRange(appKey, 0, 100);
            if (errorTypes != null) {
                for (String errorType : errorTypes) {
                    Double count = redisTemplate.opsForZSet().score(appKey, errorType);
                    errorCountMap.merge(errorType, count != null ? count.intValue() : 0, Integer::sum);
                }
            }
        }

        return errorCountMap.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .map(entry -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("error_type", entry.getKey());
                    item.put("count", entry.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    private double getDouble(Map<Object, Object> data, String key) {
        Object val = data.get(key);
        if (val == null) return 0.0;
        try {
            return Double.parseDouble(val.toString());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private int getInt(Map<Object, Object> data, String key) {
        Object val = data.get(key);
        if (val == null) return 0;
        try {
            return Integer.parseInt(val.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
