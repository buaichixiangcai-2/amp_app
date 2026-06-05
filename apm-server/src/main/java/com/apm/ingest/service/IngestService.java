package com.apm.ingest.service;

import com.apm.admin.entity.Span;
import com.apm.admin.mapper.SpanMapper;
import com.apm.ingest.model.IngestRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 数据采集服务
 */
@Slf4j
@Service
public class IngestService {

    private final SpanMapper spanMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public IngestService(SpanMapper spanMapper, StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.spanMapper = spanMapper;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 异步批量写入 MySQL
     */
    @Async("ingestExecutor")
    public void batchInsert(Long appId, List<IngestRequest.SpanDTO> spans) {
        try {
            for (IngestRequest.SpanDTO dto : spans) {
                Span span = convertToEntity(appId, dto);
                spanMapper.insert(span);

                // 更新 Redis 实时指标
                updateRealtimeMetrics(appId, dto);
            }
            log.debug("批量写入 {} 条 span, appId={}", spans.size(), appId);
        } catch (Exception e) {
            log.error("批量写入 span 异常, appId={}", appId, e);
        }
    }

    /**
     * 更新 Redis 实时统计指标
     */
    private void updateRealtimeMetrics(Long appId, IngestRequest.SpanDTO dto) {
        try {
            String bucketKey = "apm:rt:bucket:" + appId + ":" + getCurrentSecond();
            redisTemplate.opsForHash().increment(bucketKey, "total", 1);
            redisTemplate.expire(bucketKey, 70, TimeUnit.SECONDS);

            // 错误计数
            boolean isError = dto.getStatusCode() != null && dto.getStatusCode() >= 400;
            if (!isError && dto.getErrorType() != null) {
                isError = true;
            }
            if (isError) {
                redisTemplate.opsForHash().increment(bucketKey, "error", 1);
            }

            // 耗时写入 t-digest（简化版：用 Sorted Set 近似）
            String tdigestKey = "apm:rt:duration:" + appId;
            redisTemplate.opsForZSet().add(tdigestKey,
                    String.valueOf(dto.getDurationMs()),
                    dto.getDurationMs());
            redisTemplate.expire(tdigestKey, 310, TimeUnit.SECONDS);

            // 慢接口 Top（按 endpoint 维度）
            String slowKey = "apm:rt:slow:" + appId;
            redisTemplate.opsForZSet().add(slowKey, dto.getName(), dto.getDurationMs());
            redisTemplate.expire(slowKey, 310, TimeUnit.SECONDS);

            // 错误聚合
            if (isError && dto.getErrorType() != null) {
                String errorKey = "apm:rt:error:" + appId + ":" + dto.getErrorType();
                redisTemplate.opsForValue().increment(errorKey);
                redisTemplate.expire(errorKey, 310, TimeUnit.SECONDS);
            }

        } catch (Exception e) {
            log.warn("更新 Redis 实时指标失败", e);
        }
    }

    /**
     * DTO 转实体
     */
    private Span convertToEntity(Long appId, IngestRequest.SpanDTO dto) {
        Span span = new Span();
        span.setTraceId(dto.getTraceId());
        span.setSpanId(dto.getSpanId());
        span.setParentSpanId(dto.getParentSpanId());
        span.setAppId(appId);
        span.setType(dto.getType());
        span.setName(dto.getName());
        span.setMethod(dto.getMethod());
        span.setUrl(dto.getUrl());
        span.setStatusCode(dto.getStatusCode());
        span.setDurationMs(dto.getDurationMs());
        span.setClientIp(dto.getClientIp());
        span.setHost(dto.getHost());
        span.setErrorType(dto.getErrorType());
        span.setErrorStack(dto.getErrorStack());
        span.setProps(dto.getProps());
        span.setStartTime(toLocalDateTime(dto.getStartTime()));
        span.setCreatedAt(LocalDateTime.now());
        return span;
    }

    private LocalDateTime toLocalDateTime(Long millis) {
        if (millis == null) return LocalDateTime.now();
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private String getCurrentSecond() {
        return String.valueOf(System.currentTimeMillis() / 1000);
    }
}
