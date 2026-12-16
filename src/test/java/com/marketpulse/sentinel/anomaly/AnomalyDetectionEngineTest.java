package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AnomalyDetectionEngineTest {

    private AnomalyDetectionEngine engine;

    private FeedHealthMonitor healthMonitor;

    private static final Instant BASE_TIME =
        Instant.parse("2026-12-15T15:00:00Z");

    @BeforeEach
    void setUp() {

        healthMonitor = new FeedHealthMonitor(3, 5);

        engine = new AnomalyDetectionEngine(
            healthMonitor
        );
    }

    private MarketEvent createEvent(
            String symbol,
            String tradeId,
            long eventOffsetMillis,
            long delayMillis) {

        Instant eventTime =
            BASE_TIME.plusMillis(eventOffsetMillis);

        return new MarketEvent(
            "V",
            symbol,
            tradeId,
            new BigDecimal("250.50"),
            new BigDecimal("100"),
            eventTime,
            eventTime.plusMillis(delayMillis)
        );
    }

    @Test
    void shouldAcceptNormalTrade() {

        DetectionResult result = engine.detect(
            createEvent("AAPL", "101", 0, 50)
        );

        assertFalse(result.hasAnomalies());

        assertFalse(result.isDuplicate());

        assertEquals(
            FeedHealth.HEALTHY,
            result.health()
        );
    }

    @Test
    void shouldDetectDuplicateTrade() {

        MarketEvent event =
            createEvent("AAPL", "101", 0, 50);

        engine.detect(event);

        DetectionResult result =
            engine.detect(event);

        assertTrue(result.isDuplicate());

        assertEquals(1, result.anomalies().size());

        assertEquals(
            AnomalyType.DUPLICATE_TRADE,
            result.anomalies().get(0).type()
        );

        assertEquals(
            FeedHealth.DEGRADED,
            result.health()
        );
    }

    @Test
    void shouldDetectWarningLatency() {

        DetectionResult result = engine.detect(
            createEvent("AAPL", "101", 0, 750)
        );

        assertTrue(result.hasAnomalies());

        assertFalse(result.hasCriticalAnomaly());

        assertEquals(
            AnomalyType.HIGH_LATENCY,
            result.anomalies().get(0).type()
        );

        assertEquals(
            FeedHealth.DEGRADED,
            result.health()
        );
    }

    @Test
    void shouldDetectCriticalLatency() {

        DetectionResult result = engine.detect(
            createEvent("AAPL", "101", 0, 2500)
        );

        assertTrue(result.hasCriticalAnomaly());

        assertEquals(
            FeedHealth.CRITICAL,
            result.health()
        );
    }

    @Test
    void shouldDetectMultipleAnomaliesInOneEvent() {

        engine.detect(
            createEvent("AAPL", "101", 1000, 50)
        );

        DetectionResult result = engine.detect(
            createEvent("AAPL", "102", 500, 2500)
        );

        assertEquals(2, result.anomalies().size());

        assertTrue(
            result.anomalies().stream().anyMatch(
                anomaly -> anomaly.type()
                    == AnomalyType.HIGH_LATENCY
            )
        );

        assertTrue(
            result.anomalies().stream().anyMatch(
                anomaly -> anomaly.type()
                    == AnomalyType.OUT_OF_ORDER_EVENT
            )
        );

        assertEquals(
            FeedHealth.CRITICAL,
            result.health()
        );
    }

    @Test
    void shouldSkipRemainingDetectorsForDuplicate() {

        AtomicInteger invocationCount =
            new AtomicInteger(0);

        AnomalyDetector countingDetector = event -> {

            invocationCount.incrementAndGet();

            return Optional.empty();
        };

        AnomalyDetectionEngine customEngine =
            new AnomalyDetectionEngine(
                new DuplicateTradeDetector(
                    100,
                    Duration.ofMinutes(5)
                ),
                List.of(countingDetector),
                healthMonitor
            );

        MarketEvent event =
            createEvent("AAPL", "101", 0, 50);

        customEngine.detect(event);

        DetectionResult result =
            customEngine.detect(event);

        assertTrue(result.isDuplicate());

        assertEquals(1, invocationCount.get());
    }

    @Test
    void shouldEscalateConsecutiveWarnings() {

        for (int i = 0; i < 3; i++) {

            engine.detect(
                createEvent(
                    "AAPL",
                    String.valueOf(i),
                    i * 100,
                    750
                )
            );
        }

        assertEquals(
            FeedHealth.CRITICAL,
            healthMonitor.getHealth("AAPL")
        );
    }

    @Test
    void shouldRecoverAfterNormalTrades() {

        engine.detect(
            createEvent("AAPL", "101", 0, 2500)
        );

        for (int i = 1; i <= 5; i++) {

            engine.detect(
                createEvent(
                    "AAPL",
                    String.valueOf(101 + i),
                    i * 100,
                    50
                )
            );
        }

        assertEquals(
            FeedHealth.HEALTHY,
            healthMonitor.getHealth("AAPL")
        );
    }

    @Test
    void shouldMaintainIndependentSymbolHealth() {

        engine.detect(
            createEvent("AAPL", "101", 0, 2500)
        );

        DetectionResult result = engine.detect(
            createEvent("NVDA", "101", 0, 50)
        );

        assertEquals(
            FeedHealth.HEALTHY,
            result.health()
        );

        assertEquals(
            FeedHealth.CRITICAL,
            healthMonitor.getHealth("AAPL")
        );
    }

    @Test
    void shouldReturnImmutableAnomalyList() {

        DetectionResult result = engine.detect(
            createEvent("AAPL", "101", 0, 750)
        );

        assertThrows(
            UnsupportedOperationException.class,
            () -> result.anomalies().clear()
        );
    }
}