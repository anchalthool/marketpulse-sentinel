package com.marketpulse.sentinel.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import com.marketpulse.sentinel.MarketpulseSentinelApplication;
import com.marketpulse.sentinel.runtime.*;
import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootTest(classes = MarketpulseSentinelApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = "marketpulse.runtime.enabled=false")
class ApplicationContextIntegrationTest {
    @Autowired ConfigurableApplicationContext context;
    @Autowired MarketDataRuntime runtime;
    @Autowired AnalyticsRegistry registry;

    @Test void runtimeRemainsDisabled() {
        assertThat(runtime.isRunning()).isFalse();
        assertThat(context.getBeanNamesForType(MarketDataLifecycle.class)).isEmpty();
    }
    @Test void runtimeUsesSharedRegistry() {
        assertThat(runtime.getAnalyticsRegistry()).isSameAs(registry);
    }
    @Test void databaseAndRepositoriesRemainLazy() {
        var factory = context.getBeanFactory();
        for (String name : new String[]{"databaseConnection", "tradeRepository", "incidentRepository"}) {
            assertThat(factory.containsBeanDefinition(name)).isTrue();
            assertThat(factory.containsSingleton(name)).isFalse();
        }
    }
}
