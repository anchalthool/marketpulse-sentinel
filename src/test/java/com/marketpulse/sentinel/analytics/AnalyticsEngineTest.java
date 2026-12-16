package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsEngineTest {

    private long tradeId = 0;

    private MarketEvent createEvent(
            String symbol, String price, String quantity) {

        Instant timestamp =
                Instant.parse("2026-12-15T15:30:00Z")
                        .plusMillis(tradeId);

        return new MarketEvent(
                "V",
                symbol,
                String.valueOf(tradeId++),
                new BigDecimal(price),
                new BigDecimal(quantity),
                timestamp,
                timestamp.plusMillis(50)
        );
    }

    @Test
    void shouldProcessFirstTrade() {

        AnalyticsEngine engine = new AnalyticsEngine();

        StockAnalytics analytics = engine.process(
                createEvent("AAPL", "150", "10")
        );

        assertEquals(
                new BigDecimal("150"),
                analytics.getLastPrice()
        );

        assertEquals(1L, analytics.getTradeCount());

        assertEquals(
                new BigDecimal("150.000000"),
                analytics.getVwap()
        );

        assertEquals(
                new BigDecimal("10"),
                analytics.getTotalVolume()
        );
    }

    @Test
    void shouldMaintainIndependentStateForDifferentStocks() {

        AnalyticsEngine engine = new AnalyticsEngine();

        StockAnalytics apple = engine.process(
                createEvent("AAPL", "150", "10")
        );

        StockAnalytics nvidia = engine.process(
                createEvent("NVDA", "200", "20")
        );

        engine.process(
                createEvent("AAPL", "160", "30")
        );

        assertNotSame(apple, nvidia);

        assertEquals(2L, apple.getTradeCount());
        assertEquals(1L, nvidia.getTradeCount());

        assertEquals(
                new BigDecimal("160"),
                apple.getLastPrice()
        );

        assertEquals(
                new BigDecimal("200"),
                nvidia.getLastPrice()
        );

        assertEquals(
                new BigDecimal("157.500000"),
                apple.getVwap()
        );

        assertEquals(
                new BigDecimal("200.000000"),
                nvidia.getVwap()
        );

        assertEquals(
                new BigDecimal("40"),
                apple.getTotalVolume()
        );

        assertEquals(
                new BigDecimal("20"),
                nvidia.getTotalVolume()
        );
    }

    @Test
    void shouldReuseAnalyticsForSameStock() {

        AnalyticsEngine engine = new AnalyticsEngine();

        StockAnalytics first = engine.process(
                createEvent("AAPL", "150", "10")
        );

        StockAnalytics second = engine.process(
                createEvent("AAPL", "160", "20")
        );

        assertSame(first, second);

        assertEquals(2L, second.getTradeCount());
    }

    @Test
    void shouldCalculateMovingAveragesAfterWarmup() {

        AnalyticsEngine engine = new AnalyticsEngine();

        StockAnalytics analytics = engine.process(
                createEvent("AAPL", "100", "1")
        );

        assertNull(analytics.getSma20());
        assertNull(analytics.getSma50());
        assertNull(analytics.getSma200());

        for (int i = 1; i < 20; i++) {

            analytics = engine.process(
                    createEvent("AAPL", "100", "1")
            );
        }

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getSma20()
        );

        assertNull(analytics.getSma50());

        for (int i = 20; i < 50; i++) {

            analytics = engine.process(
                    createEvent("AAPL", "100", "1")
            );
        }

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getSma50()
        );

        assertNull(analytics.getSma200());

        for (int i = 50; i < 200; i++) {

            analytics = engine.process(
                    createEvent("AAPL", "100", "1")
            );
        }

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getSma200()
        );

        assertEquals(200L, analytics.getTradeCount());
    }

    @Test
    void shouldUpdateAllFinancialIndicators() {

        AnalyticsEngine engine = new AnalyticsEngine();

        StockAnalytics analytics = null;

        for (int i = 0; i < 201; i++) {

            analytics = engine.process(
                    createEvent("AAPL", "100", "10")
            );
        }

        assertNotNull(analytics);

        assertEquals(201L, analytics.getTradeCount());

        assertEquals(
                new BigDecimal("100"),
                analytics.getLastPrice()
        );

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getSma20()
        );

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getSma50()
        );

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getSma200()
        );

        assertEquals(
                new BigDecimal("100.000000"),
                analytics.getVwap()
        );

        assertEquals(
                new BigDecimal("2010"),
                analytics.getTotalVolume()
        );

        assertEquals(
                new BigDecimal("201000"),
                analytics.getTotalNotional()
        );

        assertEquals(
                0.0,
                analytics.getVolatility(),
                1e-10
        );

        assertEquals(
                new BigDecimal("100"),
                analytics.getRollingHigh()
        );

        assertEquals(
                new BigDecimal("100"),
                analytics.getRollingLow()
        );

        assertEquals(
                BigDecimal.ZERO,
                analytics.getPriceRange()
        );
    }
}