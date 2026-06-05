package com.apm.alert.channel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Webhook 通知通道
 * 支持飞书/钉钉/Slack 的通用格式
 */
@Slf4j
@Component
public class WebhookChannel {

    private final RestTemplate restTemplate;

    public WebhookChannel() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * 发送告警通知
     */
    public void send(String webhookUrl, String level, String message) {
        try {
            String emoji = "critical".equals(level) ? "🔴" : "🟡";
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            // 构建消息体（兼容飞书/钉钉）
            Map<String, Object> body = new HashMap<>();
            body.put("msg_type", "text");

            Map<String, String> content = new HashMap<>();
            content.put("text", String.format("%s [APM 告警] %s\n%s\n时间: %s", emoji, level.toUpperCase(), message, time));
            body.put("content", content);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    webhookUrl, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Webhook 告警发送成功, url={}", webhookUrl);
            } else {
                log.warn("Webhook 告警发送失败, status={}, url={}", response.getStatusCode(), webhookUrl);
            }
        } catch (Exception e) {
            log.error("Webhook 告警发送异常, url={}", webhookUrl, e);
        }
    }
}
