package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsSnapshotTest {

    private MarketEvent trade(String id, String price) {

        Instant now = Instant.now();

        return new MarketEvent(
                "V",
                "AAPL",
                id,
                new BigDecimal(price),
                new BigDecimal("10"),
                now,
                now
        );
    }

    @Test
    void shouldCaptureAnalyticsAfterTrade() {

        StockAnalytics analytics = new StockAnalytics();

        MarketEvent event = trade("1", "190");

        analytics.update(event);

        AnalyticsSnapshot snapshot =
                analytics.createSnapshot(event);

        assertEquals("AAPL", snapshot.symbol());

        assertEquals(
                new BigDecimal("190"),
                snapshot.lastPrice()
        );

        assertEquals(1, snapshot.tradeCount());

        assertEquals(
                new BigDecimal("10"),
                snapshot.totalVolume()
        );

        assertEquals(
                event.eventTime(),
                snapshot.lastEventTime()
        );
    }

    @Test
    void shouldPreservePreviousSnapshotAfterNewTrade() {

        StockAnalytics analytics = new StockAnalytics();

        MarketEvent first = trade("1", "190");

        analytics.update(first);

        AnalyticsSnapshot firstSnapshot =
                analytics.createSnapshot(first);

        MarketEvent second = trade("2", "200");

        analytics.update(second);

        AnalyticsSnapshot secondSnapshot =
                analytics.createSnapshot(second);

        assertEquals(
                new BigDecimal("190"),
                firstSnapshot.lastPrice()
        );

        assertEquals(1, firstSnapshot.tradeCount());

        assertEquals(
                new BigDecimal("200"),
                secondSnapshot.lastPrice()
        );

        assertEquals(2, secondSnapshot.tradeCount());
    }

    @Test
    void shouldReturnNullForUnavailableIndicators() {

        StockAnalytics analytics = new StockAnalytics();

        MarketEvent event = trade("1", "190");

        analytics.update(event);

        AnalyticsSnapshot snapshot =
                analytics.createSnapshot(event);

        assertNull(snapshot.sma20());
        assertNull(snapshot.sma50());
        assertNull(snapshot.sma200());
        assertNull(snapshot.volatility());
    }

    @Test
    void shouldCalculateCorrectVwap() {

        StockAnalytics analytics = new StockAnalytics();

        MarketEvent first = trade("1", "190");
        MarketEvent second = trade("2", "200");

        analytics.update(first);
        analytics.update(second);

        AnalyticsSnapshot snapshot =
                analytics.createSnapshot(second);

        assertEquals(
                0,
                new BigDecimal("195")
                        .compareTo(snapshot.vwap())
        );
    }

    @Test
    void shouldCaptureRollingPriceRange() {

        StockAnalytics analytics = new StockAnalytics();

        MarketEvent first = trade("1", "190");
        MarketEvent second = trade("2", "210");

        analytics.update(first);
        analytics.update(second);

        AnalyticsSnapshot snapshot =
                analytics.createSnapshot(second);

        assertEquals(
                new BigDecimal("210"),
                snapshot.rollingHigh()
        );

        assertEquals(
                new BigDecimal("190"),
                snapshot.rollingLow()
        );

        assertEquals(
                new BigDecimal("20"),
                snapshot.rollingRange()
        );
    }

    @Test
    void shouldRejectSnapshotBeforeAnyTrade() {

        StockAnalytics analytics = new StockAnalytics();

        MarketEvent event = trade("1", "190");

        assertThrows(
                NullPointerException.class,
                () -> analytics.createSnapshot(event)
        );
    }
}