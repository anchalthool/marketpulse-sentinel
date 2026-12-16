package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class OutOfOrderDetectorTest {

    private OutOfOrderDetector detector;

    private long tradeId;

    private static final Instant BASE_TIME =
        Instant.parse("2026-12-15T15:00:00Z");

    @BeforeEach
    void setUp() {

        detector = new OutOfOrderDetector(
            Duration.ofMillis(100)
        );

        tradeId = 0;
    }

    private MarketEvent createEvent(
            String symbol,
            long timestampMillis) {

        Instant eventTime =
            BASE_TIME.plusMillis(timestampMillis);

        return new MarketEvent(
            "V",
            symbol,
            String.valueOf(++tradeId),
            new BigDecimal("250.50"),
            new BigDecimal("100"),
            eventTime,
            BASE_TIME.plusSeconds(10)
        );
    }

    @Test
    void shouldAcceptFirstEvent() {

        assertTrue(
            detector.detect(
                createEvent("AAPL", 500)
            ).isEmpty()
        );
    }

    @Test
    void shouldAcceptChronologicalEvents() {

        detector.detect(createEvent("AAPL", 500));

        assertTrue(
            detector.detect(
                createEvent("AAPL", 600)
            ).isEmpty()
        );
    }

    @Test
    void shouldAcceptEqualTimestamps() {

        detector.detect(createEvent("AAPL", 500));

        assertTrue(
            detector.detect(
                createEvent("AAPL", 500)
            ).isEmpty()
        );
    }

    @Test
    void shouldAcceptEventsWithinTolerance() {

        detector.detect(createEvent("AAPL", 500));

        assertTrue(
            detector.detect(
                createEvent("AAPL", 450)
            ).isEmpty()
        );
    }

    @Test
    void shouldAcceptExactToleranceBoundary() {

        detector.detect(createEvent("AAPL", 500));

        assertTrue(
            detector.detect(
                createEvent("AAPL", 400)
            ).isEmpty()
        );
    }

    @Test
    void shouldDetectOutOfOrderEvent() {

        detector.detect(createEvent("AAPL", 500));

        MarketAnomaly anomaly =
            detector.detect(
                createEvent("AAPL", 399)
            ).orElseThrow();

        assertEquals(
            AnomalyType.OUT_OF_ORDER_EVENT,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.WARNING,
            anomaly.severity()
        );

        assertEquals(
            "101",
            anomaly.metadata().get("latenessMillis")
        );
    }

    @Test
    void shouldNotMoveHighWaterMarkBackward() {

        detector.detect(createEvent("AAPL", 500));

        // Accepted because lateness is only 50 ms.
        detector.detect(createEvent("AAPL", 450));

        // Must compare against 500, not 450.
        MarketAnomaly anomaly =
            detector.detect(
                createEvent("AAPL", 380)
            ).orElseThrow();

        assertEquals(
            "120",
            anomaly.metadata().get("latenessMillis")
        );
    }

    @Test
    void shouldAdvanceHighWaterMark() {

        detector.detect(createEvent("AAPL", 500));

        detector.detect(createEvent("AAPL", 800));

        MarketAnomaly anomaly =
            detector.detect(
                createEvent("AAPL", 600)
            ).orElseThrow();

        assertEquals(
            "200",
            anomaly.metadata().get("latenessMillis")
        );
    }

    @Test
    void shouldMaintainIndependentStockStates() {

        detector.detect(createEvent("AAPL", 1000));

        assertTrue(
            detector.detect(
                createEvent("NVDA", 100)
            ).isEmpty()
        );
    }

    @Test
    void shouldSupportZeroTolerance() {

        OutOfOrderDetector strictDetector =
            new OutOfOrderDetector(Duration.ZERO);

        strictDetector.detect(
            createEvent("AAPL", 500)
        );

        assertTrue(
            strictDetector.detect(
                createEvent("AAPL", 499)
            ).isPresent()
        );
    }

    @Test
    void shouldRejectNegativeTolerance() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new OutOfOrderDetector(
                Duration.ofMillis(-1)
            )
        );
    }
}