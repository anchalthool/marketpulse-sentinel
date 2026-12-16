package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.api.dto.AnomalySummaryResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AnomalyServiceTest {

    private AnomalyMetrics metrics;
    private AnomalyService service;

    @BeforeEach
    void setUp() {

        metrics = new AnomalyMetrics();

        service = new AnomalyService(metrics);
    }

    private MarketAnomaly createAnomaly(
            AnomalyType type,
            AnomalySeverity severity
    ) {

        return new MarketAnomaly(
                UUID.randomUUID(),
                type,
                severity,
                "AAPL",
                Instant.now(),
                "Test anomaly",
                Map.of()
        );
    }

    @Test
    void shouldReturnZeroInitialCounts() {

        AnomalySummaryResponse response =
                service.getSummary();

        assertEquals(0, response.totalAnomalies());

        assertEquals(0, response.criticalAnomalies());
    }

    @Test
    void shouldIncludeEveryAnomalyType() {

        AnomalySummaryResponse response =
                service.getSummary();

        assertEquals(
                AnomalyType.values().length,
                response.countsByType().size()
        );

        for (AnomalyType type : AnomalyType.values()) {

            assertTrue(
                    response.countsByType()
                            .containsKey(type.name())
            );
        }
    }

    @Test
    void shouldCountDetectedAnomalies() {

        metrics.record(createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING
        ));

        assertEquals(
                1,
                service.getSummary().totalAnomalies()
        );
    }

    @Test
    void shouldCountCriticalAnomalies() {

        metrics.record(createAnomaly(
                AnomalyType.PRICE_SPIKE,
                AnomalySeverity.CRITICAL
        ));

        assertEquals(
                1,
                service.getSummary().criticalAnomalies()
        );
    }

    @Test
    void shouldNotCountWarningAsCritical() {

        metrics.record(createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING
        ));

        assertEquals(
                0,
                service.getSummary().criticalAnomalies()
        );
    }

    @Test
    void shouldAggregateByAnomalyType() {

        metrics.record(createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING
        ));

        metrics.record(createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL
        ));

        metrics.record(createAnomaly(
                AnomalyType.DUPLICATE_TRADE,
                AnomalySeverity.INFO
        ));

        AnomalySummaryResponse response =
                service.getSummary();

        assertEquals(3, response.totalAnomalies());

        assertEquals(1, response.criticalAnomalies());

        assertEquals(
                2L,
                response.countsByType().get("HIGH_LATENCY")
        );

        assertEquals(
                1L,
                response.countsByType().get("DUPLICATE_TRADE")
        );
    }

    @Test
    void shouldReturnImmutableCounts() {

        Map<String, Long> counts =
                service.getSummary().countsByType();

        assertThrows(
                UnsupportedOperationException.class,
                () -> counts.put("HIGH_LATENCY", 100L)
        );
    }

    @Test
    void shouldPreservePreviousSummary() {

        AnomalySummaryResponse first =
                service.getSummary();

        metrics.record(createAnomaly(
                AnomalyType.STALE_FEED,
                AnomalySeverity.WARNING
        ));

        AnomalySummaryResponse second =
                service.getSummary();

        assertEquals(0, first.totalAnomalies());

        assertEquals(1, second.totalAnomalies());
    }
}