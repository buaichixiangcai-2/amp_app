package com.apm.sdk.core;

import com.apm.sdk.util.NetworkUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Span 批量上报器
 */
@Slf4j
public class SpanReporter {

    private final SpanCollector collector;
    private final ApmProperties properties;
    private final ObjectMapper objectMapper;
    private final ScheduledExecutorService scheduler;

    public SpanReporter(SpanCollector collector, ApmProperties properties) {
        this.collector = collector;
        this.properties = properties;
        this.objectMapper = new ObjectMapper();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "apm-reporter");
            t.setDaemon(true);
            return t;
        });
        start();
    }

    private void start() {
        // 定时上报
        scheduler.scheduleWithFixedDelay(this::report,
                properties.getReportInterval(),
                properties.getReportInterval(),
                TimeUnit.MILLISECONDS);

        // 定时心跳
        scheduler.scheduleWithFixedDelay(this::heartbeat,
                properties.getHeartbeatInterval(),
                properties.getHeartbeatInterval(),
                TimeUnit.MILLISECONDS);
    }

    /**
     * 批量上报 span
     */
    private void report() {
        try {
            List<SpanData> batch = collector.drain(properties.getReportBatchSize(), 1000);
            if (batch.isEmpty()) return;

            Map<String, Object> body = new HashMap<>();
            List<Map<String, Object>> spans = new ArrayList<>();
            for (SpanData span : batch) {
                Map<String, Object> map = new HashMap<>();
                map.put("trace_id", span.getTraceId());
                map.put("span_id", span.getSpanId());
                map.put("parent_span_id", span.getParentSpanId());
                map.put("type", span.getType());
                map.put("name", span.getName());
                map.put("method", span.getMethod());
                map.put("url", span.getUrl());
                map.put("status_code", span.getStatusCode());
                map.put("duration_ms", span.getDurationMs());
                map.put("client_ip", span.getClientIp());
                map.put("host", span.getHost());
                map.put("error_type", span.getErrorType());
                map.put("error_stack", span.getErrorStack());
                map.put("props", span.getProps());
                map.put("start_time", span.getStartTime());
                spans.add(map);
            }
            body.put("spans", spans);

            String jsonBody = objectMapper.writeValueAsString(body);
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            String signature = hmacSign(properties.getAppSecret(), "POST", "/api/ingest", timestamp, jsonBody);

            HttpURLConnection conn = (HttpURLConnection) new URL(properties.getServerUrl() + "/api/ingest").openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-App-Key", properties.getAppKey());
            conn.setRequestProperty("X-Timestamp", timestamp);
            conn.setRequestProperty("X-Signature", signature);
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code == 200) {
                log.debug("APM 上报成功, 条数={}", batch.size());
            } else {
                log.warn("APM 上报失败, httpCode={}", code);
            }
        } catch (Exception e) {
            log.warn("APM 上报异常: {}", e.getMessage());
        }
    }

    /**
     * 心跳上报
     */
    private void heartbeat() {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("host", NetworkUtil.getHostName());
            body.put("ip", NetworkUtil.getLocalIp());
            body.put("sdk_version", "1.0.0");
            body.put("java_version", System.getProperty("java.version"));

            String jsonBody = objectMapper.writeValueAsString(body);
            String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
            String signature = hmacSign(properties.getAppSecret(), "POST", "/api/heartbeat", timestamp, jsonBody);

            HttpURLConnection conn = (HttpURLConnection) new URL(properties.getServerUrl() + "/api/heartbeat").openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-App-Key", properties.getAppKey());
            conn.setRequestProperty("X-Timestamp", timestamp);
            conn.setRequestProperty("X-Signature", signature);
            conn.setDoOutput(true);
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }
            conn.getResponseCode();
        } catch (Exception e) {
            log.debug("APM 心跳异常: {}", e.getMessage());
        }
    }

    private String hmacSign(String secret, String method, String uri, String timestamp, String body) {
        try {
            // 与服务端 HmacUtil.sign 保持一致：METHOD\nURI\nTIMESTAMP\nBODY（原始 body）
            String stringToSign = method + "\n" + uri + "\n" + timestamp + "\n" + body;

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] result = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(result);
        } catch (Exception e) {
            throw new RuntimeException("HMAC 签名失败", e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public void shutdown() {
        scheduler.shutdown();
    }
}
