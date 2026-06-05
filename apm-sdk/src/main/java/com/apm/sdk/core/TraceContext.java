package com.apm.sdk.core;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * Trace 上下文管理（ThreadLocal + MDC）
 */
public class TraceContext {

    private static final ThreadLocal<String> TRACE_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> SPAN_ID = new ThreadLocal<>();

    public static String getTraceId() {
        String traceId = TRACE_ID.get();
        if (traceId == null) {
            traceId = generateId();
            TRACE_ID.set(traceId);
            MDC.put("trace_id", traceId);
        }
        return traceId;
    }

    public static String getSpanId() {
        String spanId = SPAN_ID.get();
        if (spanId == null) {
            spanId = generateShortId();
            SPAN_ID.set(spanId);
        }
        return spanId;
    }

    public static void setTraceId(String traceId) {
        TRACE_ID.set(traceId);
        MDC.put("trace_id", traceId);
    }

    public static void setSpanId(String spanId) {
        SPAN_ID.set(spanId);
    }

    public static void clear() {
        TRACE_ID.remove();
        SPAN_ID.remove();
        MDC.remove("trace_id");
    }

    private static String generateId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private static String generateShortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
