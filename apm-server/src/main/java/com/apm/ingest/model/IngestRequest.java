package com.apm.ingest.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * SDK 上报请求
 */
@Data
public class IngestRequest {

    @NotEmpty(message = "spans 不能为空")
    @Valid
    private List<SpanDTO> spans;

    @Data
    public static class SpanDTO {
        @JsonProperty("trace_id")
        @NotNull(message = "trace_id 不能为空")
        private String traceId;

        @JsonProperty("span_id")
        @NotNull(message = "span_id 不能为空")
        private String spanId;

        @JsonProperty("parent_span_id")
        private String parentSpanId;

        @NotNull(message = "type 不能为空")
        private String type;

        @NotNull(message = "name 不能为空")
        private String name;

        private String method;
        private String url;

        @JsonProperty("status_code")
        private Integer statusCode;

        @JsonProperty("duration_ms")
        @NotNull(message = "duration_ms 不能为空")
        private Integer durationMs;

        @JsonProperty("client_ip")
        private String clientIp;

        private String host;

        @JsonProperty("error_type")
        private String errorType;

        @JsonProperty("error_stack")
        private String errorStack;

        private String props; // JSON string

        @JsonProperty("start_time")
        @NotNull(message = "start_time 不能为空")
        private Long startTime;
    }
}
