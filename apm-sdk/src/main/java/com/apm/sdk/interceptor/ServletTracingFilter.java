package com.apm.sdk.interceptor;

import com.apm.sdk.core.SpanCollector;
import com.apm.sdk.core.SpanData;
import com.apm.sdk.core.TraceContext;
import com.apm.sdk.util.NetworkUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Servlet 入口请求埋点过滤器
 */
@Slf4j
public class ServletTracingFilter implements Filter {

    private final SpanCollector collector;

    public ServletTracingFilter(SpanCollector collector) {
        this.collector = collector;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        if (!(request instanceof HttpServletRequest httpRequest)) {
            chain.doFilter(request, response);
            return;
        }

        // 跳过 APM 自身的接口
        String uri = httpRequest.getRequestURI();
        if (uri.startsWith("/api/ingest") || uri.startsWith("/api/heartbeat") || uri.startsWith("/api/health")) {
            chain.doFilter(request, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        TraceContext.clear();
        TraceContext.getTraceId(); // 生成 traceId

        try {
            chain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;

            if (response instanceof HttpServletResponse httpResponse) {
                SpanData span = SpanData.builder()
                        .traceId(TraceContext.getTraceId())
                        .spanId(TraceContext.getSpanId())
                        .type("http")
                        .name(httpRequest.getMethod() + " " + uri)
                        .method(httpRequest.getMethod())
                        .url(buildUrl(httpRequest))
                        .statusCode(httpResponse.getStatus())
                        .durationMs((int) duration)
                        .clientIp(getClientIp(httpRequest))
                        .host(NetworkUtil.getHostName())
                        .startTime(startTime)
                        .build();

                // 错误状态码
                if (httpResponse.getStatus() >= 400) {
                    span.setErrorType("HTTP_" + httpResponse.getStatus());
                }

                collector.offer(span);
            }

            TraceContext.clear();
        }
    }

    private String buildUrl(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        return query != null ? uri + "?" + query : uri;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) {
            return ip.split(",")[0].trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isEmpty()) {
            return ip;
        }
        return request.getRemoteAddr();
    }
}
