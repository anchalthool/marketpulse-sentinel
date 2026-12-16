package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PriceAnomalyDetectorTest {

    private PriceAnomalyDetector detector;

    private long tradeId;

    private static final Instant EVENT_TIME =
        Instant.parse("2026-12-15T15:00:00Z");

    @BeforeEach
    void setUp() {

        detector = new PriceAnomalyDetector(
            10,
            3.0,
            5.0
        );

        tradeId = 0;
    }

    private MarketEvent createEvent(
            String symbol,
            double price) {

        tradeId++;

        Instant eventTime =
            EVENT_TIME.plusMillis(tradeId * 100);

        return new MarketEvent(
            "V",
            symbol,
            String.valueOf(tradeId),
            BigDecimal.valueOf(price),
            new BigDecimal("100"),
            eventTime,
            eventTime.plusMillis(50)
        );
    }

    private double warmUp(String symbol) {

        double price = 100.0;

        detector.detect(
            createEvent(symbol, price)
        );

        for (int i = 0; i < 10; i++) {

            double logReturn =
                i % 2 == 0 ? 0.001 : -0.001;

            price *= Math.exp(logReturn);

            detector.detect(
                createEvent(symbol, price)
            );
        }

        return price;
    }

    @Test
    void shouldAcceptFirstTrade() {

        assertTrue(
            detector.detect(
                createEvent("AAPL", 100)
            ).isEmpty()
        );
    }

    @Test
    void shouldNotDetectBeforeWindowIsReady() {

        detector.detect(
            createEvent("AAPL", 100)
        );

        assertTrue(
            detector.detect(
                createEvent("AAPL", 150)
            ).isEmpty()
        );
    }

    @Test
    void shouldAcceptNormalPriceMovement() {

        double price = warmUp("AAPL");

        price *= Math.exp(0.001);

        assertTrue(
            detector.detect(
                createEvent("AAPL", price)
            ).isEmpty()
        );
    }

    @Test
    void shouldDetectWarningPriceSpike() {

        double price = warmUp("AAPL");

        price *= Math.exp(0.004);

        MarketAnomaly anomaly =
            detector.detect(
                createEvent("AAPL", price)
            ).orElseThrow();

        assertEquals(
            AnomalyType.PRICE_SPIKE,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.WARNING,
            anomaly.severity()
        );
    }

    @Test
    void shouldDetectCriticalPriceSpike() {

        double price = warmUp("AAPL");

        price *= Math.exp(0.01);

        MarketAnomaly anomaly =
            detector.detect(
                createEvent("AAPL", price)
            ).orElseThrow();

        assertEquals(
            AnomalySeverity.CRITICAL,
            anomaly.severity()
        );
    }

    @Test
    void shouldDetectSuddenPriceDrop() {

        double price = warmUp("AAPL");

        price *= Math.exp(-0.01);

        MarketAnomaly anomaly =
            detector.detect(
                createEvent("AAPL", price)
            ).orElseThrow();

        assertEquals(
            AnomalyType.PRICE_SPIKE,
            anomaly.type()
        );

        assertEquals(
            AnomalySeverity.CRITICAL,
            anomaly.severity()
        );

        double zScore = Double.parseDouble(
            anomaly.metadata().get("zScore")
        );

        assertTrue(zScore < 0);
    }

    @Test
    void shouldMaintainIndependentStockStates() {

        warmUp("AAPL");

        assertTrue(
            detector.detect(
                createEvent("NVDA", 500)
            ).isEmpty()
        );

        assertTrue(
            detector.detect(
                createEvent("NVDA", 700)
            ).isEmpty()
        );
    }

    @Test
    void shouldHandleZeroVariance() {

        for (int i = 0; i < 11; i++) {

            detector.detect(
                createEvent("AAPL", 100)
            );
        }

        assertTrue(
            detector.detect(
                createEvent("AAPL", 100)
            ).isEmpty()
        );
    }

    @Test
    void shouldIncludeStatisticalMetadata() {

        double price = warmUp("AAPL");

        MarketAnomaly anomaly =
            detector.detect(
                createEvent(
                    "AAPL",
                    price * Math.exp(0.01)
                )
            ).orElseThrow();

        assertTrue(
            anomaly.metadata().containsKey("zScore")
        );

        assertTrue(
            anomaly.metadata().containsKey(
                "standardDeviation"
            )
        );

        assertTrue(
            anomaly.metadata().containsKey(
                "historicalMean"
            )
        );
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new PriceAnomalyDetector(1, 3, 5)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new PriceAnomalyDetector(10, 5, 3)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new PriceAnomalyDetector(10, 0, 5)
        );
    }
}