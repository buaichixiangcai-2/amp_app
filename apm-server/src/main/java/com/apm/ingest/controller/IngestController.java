package com.apm.ingest.controller;

import com.apm.admin.service.AppService;
import com.apm.common.response.R;
import com.apm.ingest.model.HeartbeatRequest;
import com.apm.ingest.model.IngestRequest;
import com.apm.ingest.service.IngestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.lang.management.ManagementFactory;
import java.util.HashMap;
import java.util.Map;

/**
 * 数据采集控制器
 */
@Slf4j
@RestController
@RequestMapping("/api")
public class IngestController {

    private final IngestService ingestService;
    private final AppService appService;

    @Value("${apm.ingest.max-batch-size:100}")
    private int maxBatchSize;

    public IngestController(IngestService ingestService, AppService appService) {
        this.ingestService = ingestService;
        this.appService = appService;
    }

    /**
     * SDK 批量上报接口（HMAC 鉴权由 HmacAuthFilter 完成）
     */
    @PostMapping("/ingest")
    public R<Map<String, Object>> ingest(HttpServletRequest request,
                                          @RequestBody @Valid IngestRequest ingestRequest) {
        Long appId = (Long) request.getAttribute("appId");

        if (ingestRequest.getSpans().size() > maxBatchSize) {
            return R.fail(1003, "单批不能超过 " + maxBatchSize + " 条");
        }

        ingestService.batchInsert(appId, ingestRequest.getSpans());

        Map<String, Object> data = new HashMap<>();
        data.put("ingested", ingestRequest.getSpans().size());
        return R.ok(data);
    }

    /**
     * SDK 心跳上报
     */
    @PostMapping("/heartbeat")
    public R<Map<String, Object>> heartbeat(HttpServletRequest request,
                                              @RequestBody HeartbeatRequest heartbeatRequest) {
        Long appId = (Long) request.getAttribute("appId");
        appService.updateHeartbeat(appId);

        Map<String, Object> data = new HashMap<>();
        data.put("sample_rate", 1.0);
        return R.ok(data);
    }

    /**
     * 健康检查（无需鉴权）
     */
    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("status", "UP");
        data.put("version", "1.0.0");
        data.put("uptime_seconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000);
        return R.ok(data);
    }
}
