package com.apm.sdk.autoconfigure;

import com.apm.sdk.api.ApmClient;
import com.apm.sdk.core.ApmProperties;
import com.apm.sdk.core.SpanCollector;
import com.apm.sdk.core.SpanReporter;
import com.apm.sdk.interceptor.DataSourceTracingInterceptor;
import com.apm.sdk.interceptor.RestTemplateTracingInterceptor;
import com.apm.sdk.interceptor.ServletTracingFilter;
import jakarta.servlet.Filter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;

/**
 * APM SDK 自动配置
 */
@Configuration
@ConditionalOnProperty(prefix = "apm.agent", name = "service-name")
@EnableConfigurationProperties(ApmProperties.class)
public class ApmAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SpanCollector spanCollector(ApmProperties properties) {
        SpanCollector collector = new SpanCollector(properties);
        ApmClient.init(collector);
        return collector;
    }

    @Bean
    @ConditionalOnMissingBean
    public SpanReporter spanReporter(SpanCollector collector, ApmProperties properties) {
        return new SpanReporter(collector, properties);
    }

    @Bean
    public FilterRegistrationBean<ServletTracingFilter> servletTracingFilter(SpanCollector collector) {
        FilterRegistrationBean<ServletTracingFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new ServletTracingFilter(collector));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        bean.addUrlPatterns("/*");
        return bean;
    }

    @Bean
    @ConditionalOnClass(name = "org.springframework.web.client.RestTemplate")
    public RestTemplateTracingInterceptor restTemplateTracingInterceptor(SpanCollector collector) {
        return new RestTemplateTracingInterceptor(collector);
    }

    @Bean
    @ConditionalOnClass(name = "javax.sql.DataSource")
    public DataSourceTracingInterceptor dataSourceTracingInterceptor(SpanCollector collector) {
        return new DataSourceTracingInterceptor(collector);
    }
}
