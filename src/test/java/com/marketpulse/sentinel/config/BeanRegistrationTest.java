package com.marketpulse.sentinel.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import com.marketpulse.sentinel.metrics.*;
import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.replay.*;
import com.marketpulse.sentinel.fixture.*;

class BeanRegistrationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withUserConfiguration(MetricsConfiguration.class, AnalyticsConfiguration.class,
            ReplayConfiguration.class, FixtureConfiguration.class);

    @Test void registersBeans() {
        runner.run(c -> {
            assertThat(c).hasNotFailed();
            for (Class<?> type : new Class<?>[]{MarketMetrics.class, PersistenceMetrics.class,
                AnomalyMetrics.class, IncidentPersistenceMetrics.class, AnalyticsRegistry.class,
                HistoricalReplayEngine.class, AnomalyComparator.class, ReplayService.class,
                FixtureSerializer.class, FixtureExporter.class, FixtureRunner.class}) {
                assertThat(c.getBeanNamesForType(type)).hasSize(1);
            }
        });
    }
    @Test void sharesSingletons() {
        runner.run(c -> {
            for (Class<?> type : new Class<?>[]{MarketMetrics.class, PersistenceMetrics.class,
                AnomalyMetrics.class, IncidentPersistenceMetrics.class, AnalyticsRegistry.class,
                HistoricalReplayEngine.class, AnomalyComparator.class, FixtureSerializer.class,
                FixtureRunner.class}) {
                assertThat(c.getBean(type)).isSameAs(c.getBean(type));
            }
        });
    }
    @Test void sharesMetricUpdates() {
        runner.run(c -> {
            c.getBean(MarketMetrics.class).recordProcessed();
            assertThat(c.getBean(MarketMetrics.class).getProcessed()).isEqualTo(1L);
        });
    }
    @Test void isolatesContexts() {
        runner.run(a -> {
            var first = a.getBean(MarketMetrics.class);
            first.recordProcessed();
            runner.run(b -> {
                var second = b.getBean(MarketMetrics.class);
                assertThat(second).isNotSameAs(first);
                assertThat(second.getProcessed()).isZero();
            });
        });
    }
}
