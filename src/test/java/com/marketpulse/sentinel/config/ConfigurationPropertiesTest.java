package com.marketpulse.sentinel.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

class ConfigurationPropertiesTest {
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(MarketPulseProperties.class)
    static class BindingConfiguration {}

    static ApplicationContextRunner runner() {
        return new ApplicationContextRunner()
            .withUserConfiguration(BindingConfiguration.class)
            .withPropertyValues(
                "marketpulse.symbols=AAPL,NVDA,MSFT,GS,JPM",
                "marketpulse.processing.partition-count=3",
                "marketpulse.processing.queue-capacity=10000",
                "marketpulse.persistence.queue-capacity=20000",
                "marketpulse.persistence.batch-size=500",
                "marketpulse.persistence.flush-interval=1s",
                "marketpulse.anomaly.stale-threshold=30s",
                "marketpulse.anomaly.warning-threshold=3",
                "marketpulse.anomaly.recovery-threshold=5",
                "marketpulse.incident.pre-capture=60s",
                "marketpulse.incident.post-capture=60s",
                "marketpulse.incident.buffer-capacity=50000",
                "marketpulse.incident.event-capacity=100000",
                "marketpulse.incident.persistence-queue-capacity=10",
                "marketpulse.monitoring.report-interval=5s",
                "marketpulse.monitoring.incident-check-interval=1s");
    }

    @Test void bindsAllGroups() {
        runner().run(c -> {
            assertThat(c).hasNotFailed();
            var p = c.getBean(MarketPulseProperties.class);
            assertThat(p.symbols()).containsExactlyInAnyOrder("AAPL", "NVDA", "MSFT", "GS", "JPM");
            assertThat(p.processing().partitionCount()).isEqualTo(3);
            assertThat(p.processing().queueCapacity()).isEqualTo(10000);
            assertThat(p.persistence().queueCapacity()).isEqualTo(20000);
            assertThat(p.persistence().batchSize()).isEqualTo(500);
            assertThat(p.persistence().flushInterval()).isEqualTo(Duration.ofSeconds(1));
            assertThat(p.anomaly().staleThreshold()).isEqualTo(Duration.ofSeconds(30));
            assertThat(p.anomaly().warningThreshold()).isEqualTo(3);
            assertThat(p.anomaly().recoveryThreshold()).isEqualTo(5);
            assertThat(p.incident().preCapture()).isEqualTo(Duration.ofSeconds(60));
            assertThat(p.incident().postCapture()).isEqualTo(Duration.ofSeconds(60));
            assertThat(p.incident().bufferCapacity()).isEqualTo(50000);
            assertThat(p.incident().eventCapacity()).isEqualTo(100000);
            assertThat(p.incident().persistenceQueueCapacity()).isEqualTo(10);
            assertThat(p.monitoring().reportInterval()).isEqualTo(Duration.ofSeconds(5));
            assertThat(p.monitoring().incidentCheckInterval()).isEqualTo(Duration.ofSeconds(1));
        });
    }
    @Test void rejectsInvalidPartitionCount() { invalid("processing.partition-count=0"); }
    @Test void rejectsInvalidQueueCapacity() { invalid("processing.queue-capacity=0"); }
    @Test void rejectsInvalidBatchSize() { invalid("persistence.batch-size=0"); }
    @Test void rejectsZeroFlushInterval() { invalid("persistence.flush-interval=0s"); }
    @Test void rejectsNegativeStaleThreshold() { invalid("anomaly.stale-threshold=-1s"); }
    @Test void rejectsSmallIncidentCapacity() { invalid("incident.event-capacity=1"); }
    @Test void rejectsZeroReportInterval() { invalid("monitoring.report-interval=0s"); }
    private void invalid(String property) {
        runner().withPropertyValues("marketpulse." + property).run(c -> {
            assertThat(c).hasFailed();
            assertThat(c.getStartupFailure()).hasStackTraceContaining("marketpulse");
        });
    }
}
