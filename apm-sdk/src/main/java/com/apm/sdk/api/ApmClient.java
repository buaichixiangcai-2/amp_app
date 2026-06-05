package com.apm.sdk.api;

import com.apm.sdk.core.SpanCollector;
import com.apm.sdk.core.SpanData;
import com.apm.sdk.core.TraceContext;

import java.util.concurrent.Callable;

/**
 * APM 自定义埋点 API
 * 用于业务关键节点打点
 */
public class ApmClient {

    private static SpanCollector collector;

    /**
     * 内部初始化（由自动配置调用）
     */
    public static void init(SpanCollector spanCollector) {
        collector = spanCollector;
    }

    /**
     * 追踪一段业务逻辑
     */
    public static <T> T trace(String name, Callable<T> callable) throws Exception {
        long startTime = System.currentTimeMillis();

        try {
            T result = callable.call();
            long duration = System.currentTimeMillis() - startTime;

            if (collector != null) {
                SpanData span = SpanData.builder()
                        .traceId(TraceContext.getTraceId())
                        .spanId(TraceContext.getSpanId())
                        .type("custom")
                        .name(name)
                        .durationMs((int) duration)
                        .startTime(startTime)
                        .build();
                collector.offer(span);
            }

            return result;

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;

            if (collector != null) {
                SpanData span = SpanData.builder()
                        .traceId(TraceContext.getTraceId())
                        .spanId(TraceContext.getSpanId())
                        .type("custom")
                        .name(name)
                        .durationMs((int) duration)
                        .errorType(e.getClass().getSimpleName())
                        .errorStack(e.getMessage())
                        .startTime(startTime)
                        .build();
                collector.offer(span);
            }

            throw e;
        }
    }

    /**
     * 追踪一段无返回值的业务逻辑
     */
    public static void trace(String name, Runnable runnable) {
        try {
            trace(name, () -> {
                runnable.run();
                return null;
            });
        } catch (Exception e) {
            // Runnable 不抛出受检异常，这里不会执行
            throw new RuntimeException(e);
        }
    }
}
