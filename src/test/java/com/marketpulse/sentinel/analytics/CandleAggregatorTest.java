package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.Candle;
import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CandleAggregatorTest {

    private MarketEvent createEvent(
            String price, String quantity, String time) {

        Instant timestamp = Instant.parse(time);

        return new MarketEvent(
                "V",
                "AAPL",
                time,
                new BigDecimal(price),
                new BigDecimal(quantity),
                timestamp,
                timestamp.plusMillis(50)
        );
    }

    @Test
    void shouldNotCompleteCandleOnFirstTrade() {

        CandleAggregator aggregator = new CandleAggregator();

        Optional<Candle> result = aggregator.update(
                createEvent("100", "10", "2026-12-15T15:30:05Z")
        );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldNotCompleteCandleWithinSameMinute() {

        CandleAggregator aggregator = new CandleAggregator();

        aggregator.update(
                createEvent("100", "10", "2026-12-15T15:30:05Z")
        );

        Optional<Candle> result = aggregator.update(
                createEvent("105", "20", "2026-12-15T15:30:30Z")
        );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldCalculateCorrectOHLC() {

        CandleAggregator aggregator = new CandleAggregator();

        aggregator.update(
                createEvent("100", "10", "2026-12-15T15:30:05Z")
        );

        aggregator.update(
                createEvent("105", "20", "2026-12-15T15:30:12Z")
        );

        aggregator.update(
                createEvent("97", "15", "2026-12-15T15:30:25Z")
        );

        aggregator.update(
                createEvent("110", "30", "2026-12-15T15:30:42Z")
        );

        aggregator.update(
                createEvent("107", "25", "2026-12-15T15:30:58Z")
        );

        Candle candle = aggregator.update(
                createEvent("108", "5", "2026-12-15T15:31:00Z")
        ).orElseThrow();

        assertEquals("AAPL", candle.symbol());

        assertEquals(
                Instant.parse("2026-12-15T15:30:00Z"),
                candle.windowStart()
        );

        assertEquals(new BigDecimal("100"), candle.open());
        assertEquals(new BigDecimal("110"), candle.high());
        assertEquals(new BigDecimal("97"), candle.low());
        assertEquals(new BigDecimal("107"), candle.close());
        assertEquals(new BigDecimal("100"), candle.volume());
        assertEquals(5L, candle.tradeCount());
    }

    @Test
    void shouldResetStateForNewWindow() {

        CandleAggregator aggregator = new CandleAggregator();

        aggregator.update(
                createEvent("100", "10", "2026-12-15T15:30:05Z")
        );

        aggregator.update(
                createEvent("200", "20", "2026-12-15T15:31:05Z")
        );

        Candle candle = aggregator.update(
                createEvent("300", "30", "2026-12-15T15:32:05Z")
        ).orElseThrow();

        assertEquals(new BigDecimal("200"), candle.open());
        assertEquals(new BigDecimal("200"), candle.high());
        assertEquals(new BigDecimal("200"), candle.low());
        assertEquals(new BigDecimal("200"), candle.close());
        assertEquals(new BigDecimal("20"), candle.volume());
        assertEquals(1L, candle.tradeCount());
    }

    @Test
    void shouldIgnoreTradesFromOlderWindows() {

        CandleAggregator aggregator = new CandleAggregator();

        aggregator.update(
                createEvent("100", "10", "2026-12-15T15:31:05Z")
        );

        Optional<Candle> lateResult = aggregator.update(
                createEvent("999", "500", "2026-12-15T15:30:05Z")
        );

        assertTrue(lateResult.isEmpty());

        Candle candle = aggregator.update(
                createEvent("110", "20", "2026-12-15T15:32:05Z")
        ).orElseThrow();

        assertEquals(new BigDecimal("100"), candle.high());
        assertEquals(new BigDecimal("10"), candle.volume());
        assertEquals(1L, candle.tradeCount());
    }

    @Test
    void shouldHandleMissingTradingIntervals() {

        CandleAggregator aggregator = new CandleAggregator();

        aggregator.update(
                createEvent("100", "10", "2026-12-15T15:30:05Z")
        );

        Candle first = aggregator.update(
                createEvent("200", "20", "2026-12-15T15:35:05Z")
        ).orElseThrow();

        assertEquals(
                Instant.parse("2026-12-15T15:30:00Z"),
                first.windowStart()
        );

        Candle second = aggregator.update(
                createEvent("300", "30", "2026-12-15T15:36:05Z")
        ).orElseThrow();

        assertEquals(
                Instant.parse("2026-12-15T15:35:00Z"),
                second.windowStart()
        );
    }
}