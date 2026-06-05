package com.apm.sdk.interceptor;

import com.apm.sdk.core.SpanCollector;
import com.apm.sdk.core.SpanData;
import com.apm.sdk.core.TraceContext;
import com.apm.sdk.util.NetworkUtil;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.util.concurrent.TimeUnit;

/**
 * DataSource 代理 - 拦截 SQL 执行采集耗时
 */
public class DataSourceTracingInterceptor {

    private final SpanCollector collector;

    public DataSourceTracingInterceptor(SpanCollector collector) {
        this.collector = collector;
    }

    /**
     * 包装 DataSource
     */
    public DataSource wrap(DataSource original) {
        return (DataSource) Proxy.newProxyInstance(
                original.getClass().getClassLoader(),
                new Class[]{DataSource.class},
                new DataSourceInvocationHandler(original));
    }

    private class DataSourceInvocationHandler implements InvocationHandler {
        private final DataSource original;

        DataSourceInvocationHandler(DataSource original) {
            this.original = original;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Object result = method.invoke(original, args);

            if ("getConnection".equals(method.getName()) && result instanceof Connection) {
                return wrapConnection((Connection) result);
            }
            return result;
        }

        private Connection wrapConnection(Connection connection) {
            return (Connection) Proxy.newProxyInstance(
                    connection.getClass().getClassLoader(),
                    new Class[]{Connection.class},
                    new ConnectionInvocationHandler(connection));
        }
    }

    private class ConnectionInvocationHandler implements InvocationHandler {
        private final Connection connection;

        ConnectionInvocationHandler(Connection connection) {
            this.connection = connection;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if ("prepareStatement".equals(method.getName()) || "prepareCall".equals(method.getName())) {
                String sql = (String) args[0];
                long startTime = System.currentTimeMillis();

                try {
                    Object result = method.invoke(connection, args);
                    long duration = System.currentTimeMillis() - startTime;

                    // 记录 SQL 执行
                    recordSpan(sql, (int) duration, startTime, null);
                    return result;

                } catch (Exception e) {
                    long duration = System.currentTimeMillis() - startTime;
                    recordSpan(sql, (int) duration, startTime, e);
                    throw e;
                }
            }

            if ("close".equals(method.getName())) {
                return method.invoke(connection);
            }

            return method.invoke(connection, args);
        }

        private void recordSpan(String sql, int durationMs, long startTime, Exception error) {
            // 脱敏 SQL 参数
            String desensitizedSql = desensitizeSql(sql);

            SpanData span = SpanData.builder()
                    .traceId(TraceContext.getTraceId())
                    .spanId(TraceContext.getSpanId())
                    .type("sql")
                    .name(desensitizedSql)
                    .durationMs(durationMs)
                    .host(NetworkUtil.getHostName())
                    .startTime(startTime)
                    .build();

            if (error != null) {
                span.setErrorType(error.getClass().getSimpleName());
                span.setErrorStack(error.getMessage());
            }

            collector.offer(span);
        }

        private String desensitizeSql(String sql) {
            // 简单脱敏：替换 ? 参数为 ***
            return sql.replaceAll("'[^']*'", "'***'")
                       .replaceAll("\\?", "***");
        }
    }
}
