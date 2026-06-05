package com.apm.stats.websocket;

import com.apm.auth.service.JwtService;
import com.apm.stats.service.DashboardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 实时数据推送
 */
@Slf4j
@Component
public class RealtimeWebSocketHandler extends TextWebSocketHandler {

    private final JwtService jwtService;
    private final DashboardService dashboardService;
    private final ObjectMapper objectMapper;

    // sessionId -> WebSocketSession
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public RealtimeWebSocketHandler(JwtService jwtService,
                                     DashboardService dashboardService,
                                     ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.dashboardService = dashboardService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String query = session.getUri() != null ? session.getUri().getQuery() : null;
        if (query != null && query.startsWith("token=")) {
            String token = query.substring(6);
            try {
                jwtService.validateToken(token);
                sessions.put(session.getId(), session);
                log.info("WebSocket 连接建立: {}", session.getId());
            } catch (Exception e) {
                log.warn("WebSocket Token 校验失败: {}", e.getMessage());
                session.close(CloseStatus.NOT_ACCEPTABLE);
            }
        } else {
            session.close(CloseStatus.NOT_ACCEPTABLE);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        if (message.getPayload().contains("ping")) {
            session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        log.info("WebSocket 连接关闭: {}", session.getId());
    }

    /**
     * 定时推送实时数据（每 2 秒）
     */
    @Scheduled(fixedRate = 2000)
    public void pushRealtimeData() {
        if (sessions.isEmpty()) return;

        try {
            Map<String, Object> stats = dashboardService.getRealtimeDashboard(null, "60s");

            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("type", "realtime");
            msg.put("timestamp", System.currentTimeMillis());
            msg.put("data", stats);

            String json = objectMapper.writeValueAsString(msg);
            TextMessage textMessage = new TextMessage(json);

            Iterator<Map.Entry<String, WebSocketSession>> it = sessions.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, WebSocketSession> entry = it.next();
                try {
                    WebSocketSession ws = entry.getValue();
                    if (ws.isOpen()) {
                        ws.sendMessage(textMessage);
                    } else {
                        it.remove();
                    }
                } catch (Exception e) {
                    log.warn("WebSocket 推送失败, sessionId={}", entry.getKey());
                    it.remove();
                }
            }
        } catch (Exception e) {
            log.error("WebSocket 推送异常", e);
        }
    }
}
