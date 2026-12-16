package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class StaleFeedDetectorTest {

    private StaleFeedDetector detector;

    private AtomicLong nanoClock;

    private static final Instant MARKET_TIME =
        Instant.parse("2026-12-15T15:30:00Z");

    @BeforeEach
    void setUp() {

        nanoClock = new AtomicLong(0);

        Clock wallClock = Clock.fixed(
            MARKET_TIME,
            ZoneOffset.UTC
        );

        detector = new StaleFeedDetector(
            Duration.ofSeconds(30),
            wallClock,
            nanoClock::get
        );

        detector.registerSymbols(
            Set.of("AAPL")
        );
    }

    private void advanceSeconds(long seconds) {

        nanoClock.addAndGet(
            Duration.ofSeconds(seconds).toNanos()
        );
    }

    private MarketEvent createEvent(String symbol) {

        return new MarketEvent(
            "V",
            symbol,
            "TEST-101",
            new BigDecimal("250.50"),
            new BigDecimal("100"),
            MARKET_TIME,
            MARKET_TIME.plusMillis(50)
        );
    }

    @Test
    void shouldNotAlertImmediatelyAfterRegistration() {

        assertTrue(detector.check().isEmpty());
    }

    @Test
    void shouldNotAlertBeforeThreshold() {

        advanceSeconds(29);

        assertTrue(detector.check().isEmpty());
    }

    @Test
    void shouldDetectStaleFeedAtThreshold() {

        advanceSeconds(30);

        List<MarketAnomaly> anomalies =
            detector.check();

        assertEquals(1, anomalies.size());

        MarketAnomaly anomaly = anomalies.get(0);

        assertEquals(
            AnomalyType.STALE_FEED,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.WARNING,
            anomaly.severity()
        );

        assertEquals("AAPL", anomaly.symbol());

        assertEquals(
            "30000",
            anomaly.metadata().get("elapsedMillis")
        );
    }

    @Test
    void shouldNotGenerateRepeatedAlerts() {

        advanceSeconds(30);

        assertEquals(1, detector.check().size());

        advanceSeconds(30);

        assertTrue(detector.check().isEmpty());
    }

    @Test
    void shouldResetTimerWhenTradeArrives() {

        advanceSeconds(25);

        detector.recordEvent(
            createEvent("AAPL")
        );

        advanceSeconds(10);

        assertTrue(detector.check().isEmpty());
    }

    @Test
    void shouldDetectNewStalePeriodAfterRecovery() {

        advanceSeconds(30);

        assertEquals(1, detector.check().size());

        detector.recordEvent(
            createEvent("AAPL")
        );

        assertTrue(detector.check().isEmpty());

        advanceSeconds(30);

        assertEquals(1, detector.check().size());
    }

    @Test
    void shouldMonitorStocksIndependently() {

        detector.registerSymbols(
            Set.of("NVDA")
        );

        advanceSeconds(20);

        detector.recordEvent(
            createEvent("AAPL")
        );

        advanceSeconds(10);

        List<MarketAnomaly> anomalies =
            detector.check();

        assertEquals(1, anomalies.size());

        assertEquals(
            "NVDA",
            anomalies.get(0).symbol()
        );
    }

    @Test
    void shouldNotAlertOutsideMarketHours() {

        Clock closedMarketClock = Clock.fixed(
            Instant.parse("2026-12-15T23:00:00Z"),
            ZoneOffset.UTC
        );

        StaleFeedDetector closedDetector =
            new StaleFeedDetector(
                Duration.ofSeconds(30),
                closedMarketClock,
                nanoClock::get
            );

        closedDetector.registerSymbols(
            Set.of("AAPL")
        );

        advanceSeconds(120);

        assertTrue(closedDetector.check().isEmpty());
    }

    @Test
    void shouldNotAlertDuringWeekend() {

        Clock weekendClock = Clock.fixed(
            Instant.parse("2026-12-19T15:30:00Z"),
            ZoneOffset.UTC
        );

        StaleFeedDetector weekendDetector =
            new StaleFeedDetector(
                Duration.ofSeconds(30),
                weekendClock,
                nanoClock::get
            );

        weekendDetector.registerSymbols(
            Set.of("AAPL")
        );

        advanceSeconds(120);

        assertTrue(weekendDetector.check().isEmpty());
    }

    @Test
    void shouldRejectInvalidThreshold() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new StaleFeedDetector(
                Duration.ZERO
            )
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new StaleFeedDetector(
                Duration.ofSeconds(-1)
            )
        );
    }
}