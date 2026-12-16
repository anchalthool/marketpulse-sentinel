package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class DuplicateTradeDetectorTest {

    private DuplicateTradeDetector detector;

    private AtomicLong clock;

    private static final Instant EVENT_TIME =
        Instant.parse("2026-12-15T15:00:00Z");

    @BeforeEach
    void setUp() {

        clock = new AtomicLong(0);

        detector = new DuplicateTradeDetector(
            3,
            Duration.ofMinutes(5),
            clock::get
        );
    }

    private MarketEvent createEvent(
            String exchange,
            String symbol,
            String tradeId,
            Instant eventTime) {

        return new MarketEvent(
            exchange,
            symbol,
            tradeId,
            new BigDecimal("250.50"),
            new BigDecimal("100"),
            eventTime,
            eventTime.plusMillis(50)
        );
    }

    private MarketEvent createEvent(String tradeId) {

        return createEvent(
            "V",
            "AAPL",
            tradeId,
            EVENT_TIME
        );
    }

    @Test
    void shouldAcceptUniqueTrade() {

        assertTrue(
            detector.detect(createEvent("101")).isEmpty()
        );

        assertEquals(1, detector.size());
    }

    @Test
    void shouldDetectDuplicateTrade() {

        MarketEvent event = createEvent("101");

        detector.detect(event);

        MarketAnomaly anomaly =
            detector.detect(event).orElseThrow();

        assertEquals(
            AnomalyType.DUPLICATE_TRADE,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.WARNING,
            anomaly.severity()
        );

        assertEquals(1, detector.size());
    }

    @Test
    void shouldDistinguishDifferentSymbols() {

        detector.detect(createEvent("101"));

        MarketEvent nvda = createEvent(
            "V", "NVDA", "101", EVENT_TIME
        );

        assertTrue(detector.detect(nvda).isEmpty());

        assertEquals(2, detector.size());
    }

    @Test
    void shouldDistinguishDifferentExchanges() {

        detector.detect(createEvent("101"));

        MarketEvent otherExchange = createEvent(
            "Q", "AAPL", "101", EVENT_TIME
        );

        assertTrue(
            detector.detect(otherExchange).isEmpty()
        );
    }

    @Test
    void shouldDistinguishDifferentTradingDates() {

        detector.detect(createEvent("101"));

        MarketEvent nextDay = createEvent(
            "V",
            "AAPL",
            "101",
            EVENT_TIME.plus(Duration.ofDays(1))
        );

        assertTrue(
            detector.detect(nextDay).isEmpty()
        );
    }

    @Test
    void shouldEvictOldestEntryWhenCacheIsFull() {

        detector.detect(createEvent("101"));
        detector.detect(createEvent("102"));
        detector.detect(createEvent("103"));

        assertEquals(3, detector.size());

        detector.detect(createEvent("104"));

        assertEquals(3, detector.size());

        // Trade 101 should have been evicted.

        assertTrue(
            detector.detect(createEvent("101")).isEmpty()
        );

        assertEquals(3, detector.size());
    }

    @Test
    void shouldDetectDuplicateBeforeTtlExpires() {

        MarketEvent event = createEvent("101");

        detector.detect(event);

        clock.addAndGet(
            Duration.ofMinutes(4).toNanos()
        );

        assertTrue(
            detector.detect(event).isPresent()
        );
    }

    @Test
    void shouldAcceptTradeAfterTtlExpires() {

        MarketEvent event = createEvent("101");

        detector.detect(event);

        clock.addAndGet(
            Duration.ofMinutes(5).toNanos()
        );

        assertTrue(
            detector.detect(event).isEmpty()
        );

        assertEquals(1, detector.size());
    }

    @Test
    void shouldNotRefreshTtlOnDuplicate() {

        MarketEvent event = createEvent("101");

        detector.detect(event);

        clock.addAndGet(
            Duration.ofMinutes(4).toNanos()
        );

        assertTrue(
            detector.detect(event).isPresent()
        );

        clock.addAndGet(
            Duration.ofMinutes(1).toNanos()
        );

        assertTrue(
            detector.detect(event).isEmpty()
        );
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new DuplicateTradeDetector(
                0, Duration.ofMinutes(5)
            )
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new DuplicateTradeDetector(
                3, Duration.ZERO
            )
        );
    }
}