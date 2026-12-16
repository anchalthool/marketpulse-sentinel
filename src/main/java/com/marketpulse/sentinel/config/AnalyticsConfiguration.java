package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.analytics.AnalyticsRegistry;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AnalyticsConfiguration {

    @Bean
    public AnalyticsRegistry analyticsRegistry() {

        return new AnalyticsRegistry();
    }
}