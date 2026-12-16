package com.marketpulse.sentinel.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.metrics.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.persistence.IncidentPersistenceQueue;

class WorkerIsolationTest {
    private final ApplicationContextRunner runner = ConfigurationPropertiesTest.runner()
        .withUserConfiguration(AnomalyConfiguration.class, AnalyticsConfiguration.class,
            MetricsConfiguration.class, IncidentConfiguration.class);

    @Test void createsDistinctAnomalyEngines() {
        runner.run(c -> {
            assertThat(c).hasNotFailed();
            var factory = c.getBean(AnomalyEngineFactory.class);
            assertThat(factory.create()).isNotSameAs(factory.create());
        });
    }
    @Test void sharesHealthMonitorAndRegistry() {
        runner.run(c -> {
            assertThat(c.getBean(FeedHealthMonitor.class)).isSameAs(c.getBean(FeedHealthMonitor.class));
            assertThat(c.getBean(AnalyticsRegistry.class)).isSameAs(c.getBean(AnalyticsRegistry.class));
        });
    }
    @Test void configuresIncidentQueueCapacity() {
        runner.run(c -> {
            var queue = c.getBean(IncidentPersistenceQueue.class);
            assertThat(queue.capacity()).isEqualTo(10);
            assertThat(queue.isEmpty()).isTrue();
            assertThat(c.getBean(IncidentRecorder.class)).isSameAs(c.getBean(IncidentRecorder.class));
            assertThat(c.getBean(IncidentPersistenceHandler.class)).isNotNull();
        });
    }
}
