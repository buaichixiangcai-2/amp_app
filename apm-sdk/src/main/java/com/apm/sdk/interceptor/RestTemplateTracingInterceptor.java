package com.apm.sdk.interceptor;

import com.apm.sdk.core.SpanCollector;
import com.apm.sdk.core.SpanData;
import com.apm.sdk.core.TraceContext;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/**
 * RestTemplate 调用埋点拦截器
 */
public class RestTemplateTracingInterceptor implements ClientHttpRequestInterceptor {

    private final SpanCollector collector;

    public RestTemplateTracingInterceptor(SpanCollector collector) {
        this.collector = collector;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                         ClientHttpRequestExecution execution) throws IOException {
        long startTime = System.currentTimeMillis();

        try {
            ClientHttpResponse response = execution.execute(request, body);
            long duration = System.currentTimeMillis() - startTime;

            SpanData span = SpanData.builder()
                    .traceId(TraceContext.getTraceId())
                    .spanId(TraceContext.getSpanId())
                    .type("http")
                    .name(request.getMethod() + " " + request.getURI().getPath())
                    .method(request.getMethod().name())
                    .url(request.getURI().toString())
                    .statusCode(response.getStatusCode().value())
                    .durationMs((int) duration)
                    .host(request.getURI().getHost())
                    .startTime(startTime)
                    .build();

            if (response.getStatusCode().value() >= 400) {
                span.setErrorType("HTTP_" + response.getStatusCode().value());
            }

            collector.offer(span);
            return response;

        } catch (IOException e) {
            long duration = System.currentTimeMillis() - startTime;

            SpanData span = SpanData.builder()
                    .traceId(TraceContext.getTraceId())
                    .spanId(TraceContext.getSpanId())
                    .type("http")
                    .name(request.getMethod() + " " + request.getURI().getPath())
                    .method(request.getMethod().name())
                    .url(request.getURI().toString())
                    .durationMs((int) duration)
                    .host(request.getURI().getHost())
                    .errorType(e.getClass().getSimpleName())
                    .errorStack(e.getMessage())
                    .startTime(startTime)
                    .build();

            collector.offer(span);
            throw e;
        }
    }
}
