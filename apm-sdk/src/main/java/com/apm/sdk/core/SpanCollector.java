package com.apm.sdk.core;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Span 数据收集器（内存队列）
 */
@Slf4j
public class SpanCollector {

    private final BlockingQueue<SpanData> queue;
    private final ApmProperties properties;

    public SpanCollector(ApmProperties properties) {
        this.properties = properties;
        this.queue = new ArrayBlockingQueue<>(properties.getMaxQueueSize());
    }

    /**
     * 提交 span 到队列
     */
    public void offer(SpanData span) {
        if (!queue.offer(span)) {
            log.debug("APM 队列已满，丢弃 span");
        }
    }

    /**
     * 批量获取（阻塞直到有数据或超时）
     */
    public List<SpanData> drain(int maxSize, long timeoutMs) {
        List<SpanData> batch = new ArrayList<>();

        // 先非阻塞获取
        queue.drainTo(batch, maxSize);

        if (batch.isEmpty()) {
            try {
                // 等待第一条数据
                SpanData first = queue.poll(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (first != null) {
                    batch.add(first);
                    // 然后非阻塞获取更多
                    queue.drainTo(batch, maxSize - 1);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return batch;
    }

    public int size() {
        return queue.size();
    }
}
