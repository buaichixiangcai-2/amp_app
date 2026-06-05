package com.apm.ingest.filter;

import com.apm.admin.entity.App;
import com.apm.admin.service.AppService;
import com.apm.common.constant.ErrorCode;
import com.apm.common.response.R;
import com.apm.common.util.HmacUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * HMAC 签名校验过滤器
 * 仅拦截 /api/ingest 和 /api/heartbeat
 */
@Slf4j
@Component
@Order(1)
public class HmacAuthFilter implements Filter {

    private final AppService appService;
    private final ObjectMapper objectMapper;

    @Value("${apm.ingest.timestamp-tolerance:300}")
    private long timestampTolerance;

    @Value("${apm.ingest.hmac.enabled:true}")
    private boolean hmacEnabled;

    public HmacAuthFilter(AppService appService, ObjectMapper objectMapper) {
        this.appService = appService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String uri = httpRequest.getRequestURI();

        // 仅拦截 SDK 上报接口
        if (!uri.startsWith("/api/ingest") && !uri.startsWith("/api/heartbeat")) {
            chain.doFilter(request, response);
            return;
        }

        // 包装请求以支持多次读取 body
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(httpRequest);

        try {
            String appKey = wrappedRequest.getHeader("X-App-Key");
            String timestamp = wrappedRequest.getHeader("X-Timestamp");
            String signature = wrappedRequest.getHeader("X-Signature");

            // 1. 检查必要参数
            if (appKey == null || timestamp == null || signature == null) {
                sendError(httpResponse, 401, ErrorCode.SIGN_INVALID.getCode(), "缺少认证头");
                return;
            }

            // 2. 时间戳防重放
            long requestTime;
            try {
                requestTime = Long.parseLong(timestamp);
            } catch (NumberFormatException e) {
                sendError(httpResponse, 401, ErrorCode.TIMESTAMP_EXPIRED.getCode(), "时间戳格式错误");
                return;
            }
            long currentTime = System.currentTimeMillis() / 1000;
            if (Math.abs(currentTime - requestTime) > timestampTolerance) {
                sendError(httpResponse, 401, ErrorCode.TIMESTAMP_EXPIRED.getCode(), "请求时间戳已过期");
                return;
            }

            // 3. 查询应用
            App app = appService.getByAppKey(appKey);
            if (app == null) {
                sendError(httpResponse, 401, ErrorCode.SIGN_INVALID.getCode(), "应用不存在");
                return;
            }
            if (app.getStatus() != 1) {
                sendError(httpResponse, 403, ErrorCode.APP_DISABLED.getCode(), "应用已停用");
                return;
            }

            // 4. 读取并缓存请求体
            wrappedRequest.getInputStream(); // 触发缓存
            byte[] bodyBytes = wrappedRequest.getContentAsByteArray();
            String body = new String(bodyBytes, StandardCharsets.UTF_8);

            // 5. HMAC 签名校验
            if (hmacEnabled) {
                String secret = appService.decryptSecret(app.getSecretEncrypted());
                String method = wrappedRequest.getMethod();
                boolean valid = HmacUtil.verify(secret, method, uri, timestamp, body, signature);
                if (!valid) {
                    sendError(httpResponse, 401, ErrorCode.SIGN_INVALID.getCode(), "签名校验失败");
                    return;
                }
            } else {
                log.debug("HMAC 签名校验已通过配置禁用");
            }

            // 6. 设置请求属性供后续 Controller 使用
            wrappedRequest.setAttribute("appId", app.getId());
            wrappedRequest.setAttribute("appKey", appKey);

            // 7. 传递包装后的请求（Controller 可以再次读取 body）
            chain.doFilter(wrappedRequest, response);

        } catch (Exception e) {
            log.error("HMAC 校验异常", e);
            sendError(httpResponse, 500, ErrorCode.SERVER_ERROR.getCode(), "服务内部错误");
        }
    }

    private void sendError(HttpServletResponse response, int httpStatus, int code, String msg) throws IOException {
        response.setStatus(httpStatus);
        response.setContentType("application/json;charset=UTF-8");
        R<Void> result = R.fail(code, msg);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}
