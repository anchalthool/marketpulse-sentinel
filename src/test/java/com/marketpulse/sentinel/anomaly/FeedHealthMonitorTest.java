package com.marketpulse.sentinel.anomaly;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FeedHealthMonitorTest {

    private FeedHealthMonitor monitor;

    @BeforeEach
    void setUp() {

        monitor = new FeedHealthMonitor(3, 5);
    }

    private MarketAnomaly createAnomaly(
            String symbol,
            AnomalySeverity severity) {

        return new MarketAnomaly(
            UUID.randomUUID(),
            AnomalyType.HIGH_LATENCY,
            severity,
            symbol,
            Instant.parse("2026-12-15T15:00:00Z"),
            "Synthetic test anomaly",
            Map.of()
        );
    }

    private FeedHealth warning(String symbol) {

        return monitor.recordObservation(
            symbol,
            List.of(
                createAnomaly(
                    symbol,
                    AnomalySeverity.WARNING
                )
            )
        );
    }

    private FeedHealth critical(String symbol) {

        return monitor.recordObservation(
            symbol,
            List.of(
                createAnomaly(
                    symbol,
                    AnomalySeverity.CRITICAL
                )
            )
        );
    }

    private FeedHealth normal(String symbol) {

        return monitor.recordObservation(
            symbol,
            List.of()
        );
    }

    @Test
    void shouldRemainHealthyForNormalEvents() {

        assertEquals(
            FeedHealth.HEALTHY,
            normal("AAPL")
        );
    }

    @Test
    void shouldDegradeAfterFirstWarning() {

        assertEquals(
            FeedHealth.DEGRADED,
            warning("AAPL")
        );
    }

    @Test
    void shouldEscalateAfterConsecutiveWarnings() {

        assertEquals(
            FeedHealth.DEGRADED,
            warning("AAPL")
        );

        assertEquals(
            FeedHealth.DEGRADED,
            warning("AAPL")
        );

        assertEquals(
            FeedHealth.CRITICAL,
            warning("AAPL")
        );
    }

    @Test
    void shouldImmediatelyEscalateCriticalAnomaly() {

        assertEquals(
            FeedHealth.CRITICAL,
            critical("AAPL")
        );
    }

    @Test
    void shouldRemainCriticalWhenWarningArrives() {

        critical("AAPL");

        assertEquals(
            FeedHealth.CRITICAL,
            warning("AAPL")
        );
    }

    @Test
    void shouldEnterRecoveryAfterNormalEvent() {

        critical("AAPL");

        assertEquals(
            FeedHealth.RECOVERING,
            normal("AAPL")
        );
    }

    @Test
    void shouldRecoverAfterFiveNormalEvents() {

        critical("AAPL");

        for (int i = 0; i < 4; i++) {

            assertEquals(
                FeedHealth.RECOVERING,
                normal("AAPL")
            );
        }

        assertEquals(
            FeedHealth.HEALTHY,
            normal("AAPL")
        );
    }

    @Test
    void shouldInterruptRecoveryOnWarning() {

        critical("AAPL");

        normal("AAPL");
        normal("AAPL");

        assertEquals(
            FeedHealth.DEGRADED,
            warning("AAPL")
        );

        // Recovery counter must restart.

        for (int i = 0; i < 4; i++) {

            assertEquals(
                FeedHealth.RECOVERING,
                normal("AAPL")
            );
        }

        assertEquals(
            FeedHealth.HEALTHY,
            normal("AAPL")
        );
    }

    @Test
    void shouldResetConsecutiveWarnings() {

        warning("AAPL");
        warning("AAPL");

        normal("AAPL");

        assertEquals(
            FeedHealth.DEGRADED,
            warning("AAPL")
        );
    }

    @Test
    void shouldMaintainIndependentStockHealth() {

        critical("AAPL");

        warning("NVDA");

        normal("GS");

        assertEquals(
            FeedHealth.CRITICAL,
            monitor.getHealth("AAPL")
        );

        assertEquals(
            FeedHealth.DEGRADED,
            monitor.getHealth("NVDA")
        );

        assertEquals(
            FeedHealth.HEALTHY,
            monitor.getHealth("GS")
        );
    }

    @Test
    void shouldPrioritizeCriticalOverWarning() {

        FeedHealth health =
            monitor.recordObservation(
                "AAPL",
                List.of(
                    createAnomaly(
                        "AAPL",
                        AnomalySeverity.WARNING
                    ),
                    createAnomaly(
                        "AAPL",
                        AnomalySeverity.CRITICAL
                    )
                )
            );

        assertEquals(
            FeedHealth.CRITICAL,
            health
        );
    }

    @Test
    void shouldCountMultipleWarningsAsOneObservation() {

        FeedHealth health =
            monitor.recordObservation(
                "AAPL",
                List.of(
                    createAnomaly(
                        "AAPL",
                        AnomalySeverity.WARNING
                    ),
                    createAnomaly(
                        "AAPL",
                        AnomalySeverity.WARNING
                    ),
                    createAnomaly(
                        "AAPL",
                        AnomalySeverity.WARNING
                    )
                )
            );

        assertEquals(
            FeedHealth.DEGRADED,
            health
        );
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new FeedHealthMonitor(0, 5)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new FeedHealthMonitor(3, 0)
        );
    }
}