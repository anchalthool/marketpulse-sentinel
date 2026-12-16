package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LatencyDetectorTest {

    private LatencyDetector detector;

    @BeforeEach
    void setUp() {

        detector = new LatencyDetector(
            500,
            2000,
            100
        );
    }

    private MarketEvent createEvent(long delayMillis) {

        Instant eventTime =
            Instant.parse("2026-12-15T15:00:00Z");

        return new MarketEvent(
            "V",
            "AAPL",
            "TEST-101",
            new BigDecimal("250.50"),
            new BigDecimal("100"),
            eventTime,
            eventTime.plusMillis(delayMillis)
        );
    }

    @Test
    void shouldAcceptNormalLatency() {

        MarketEvent event = createEvent(50);

        assertTrue(detector.detect(event).isEmpty());
    }

    @Test
    void shouldAcceptLatencyBelowWarningThreshold() {

        MarketEvent event = createEvent(499);

        assertTrue(detector.detect(event).isEmpty());
    }

    @Test
    void shouldDetectWarningLatency() {

        MarketEvent event = createEvent(500);

        MarketAnomaly anomaly =
            detector.detect(event).orElseThrow();

        assertEquals(
            AnomalyType.HIGH_LATENCY,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.WARNING,
            anomaly.severity()
        );
    }

    @Test
    void shouldDetectCriticalLatency() {

        MarketEvent event = createEvent(2000);

        MarketAnomaly anomaly =
            detector.detect(event).orElseThrow();

        assertEquals(
            AnomalyType.HIGH_LATENCY,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.CRITICAL,
            anomaly.severity()
        );
    }

    @Test
    void shouldDetectClockSkew() {

        MarketEvent event = createEvent(-101);

        MarketAnomaly anomaly =
            detector.detect(event).orElseThrow();

        assertEquals(
            AnomalyType.CLOCK_SKEW,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.WARNING,
            anomaly.severity()
        );
    }

    @Test
    void shouldTolerateMinorClockSkew() {

        MarketEvent event = createEvent(-100);

        assertTrue(detector.detect(event).isEmpty());
    }

    @Test
    void shouldIncludeAnomalyMetadata() {

        MarketEvent event = createEvent(750);

        MarketAnomaly anomaly =
            detector.detect(event).orElseThrow();

        assertEquals("AAPL", anomaly.symbol());

        assertEquals(
            "750",
            anomaly.metadata().get("observedDelayMillis")
        );

        assertEquals(
            "TEST-101",
            anomaly.metadata().get("tradeId")
        );
    }

    @Test
    void shouldRejectInvalidThresholds() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new LatencyDetector(0, 2000, 100)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new LatencyDetector(500, 400, 100)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new LatencyDetector(500, 2000, -1)
        );
    }
}