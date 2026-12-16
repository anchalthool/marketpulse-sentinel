package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.MarketEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class VolumeWeightedAveragePriceTest {

    private MarketEvent createEvent(
            String price, String quantity) {

        Instant timestamp =
                Instant.parse("2026-12-15T15:30:00Z");

        return new MarketEvent(
                "V",
                "AAPL",
                "trade-1",
                new BigDecimal(price),
                new BigDecimal(quantity),
                timestamp,
                timestamp.plusMillis(50)
        );
    }

    @Test
    void shouldReturnNullWhenNoTradesExist() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        assertNull(vwap.getVwap());
    }

    @Test
    void shouldCalculateSingleTradeVwap() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        vwap.update(createEvent("100", "10"));

        assertEquals(
                new BigDecimal("100.000000"),
                vwap.getVwap()
        );
    }

    @Test
    void shouldCalculateWeightedAverage() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        vwap.update(createEvent("100", "10"));
        vwap.update(createEvent("102", "100"));
        vwap.update(createEvent("105", "20"));

        assertEquals(
                new BigDecimal("102.307692"),
                vwap.getVwap()
        );
    }

    @Test
    void shouldCalculateTotalVolume() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        vwap.update(createEvent("100", "10"));
        vwap.update(createEvent("102", "100"));

        assertEquals(
                new BigDecimal("110"),
                vwap.getTotalVolume()
        );
    }

    @Test
    void shouldCalculateTotalNotional() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        vwap.update(createEvent("100", "10"));
        vwap.update(createEvent("102", "100"));

        assertEquals(
                new BigDecimal("11200"),
                vwap.getTotalNotional()
        );
    }

    @Test
    void shouldResetAccumulatedValues() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        vwap.update(createEvent("100", "10"));

        vwap.reset();

        assertNull(vwap.getVwap());
        assertEquals(
                BigDecimal.ZERO, vwap.getTotalVolume()
        );
        assertEquals(
                BigDecimal.ZERO, vwap.getTotalNotional()
        );

        vwap.update(createEvent("200", "5"));

        assertEquals(
                new BigDecimal("200.000000"),
                vwap.getVwap()
        );
    }

    @Test
    void shouldHandleDecimalPrecision() {

        VolumeWeightedAveragePrice vwap =
                new VolumeWeightedAveragePrice();

        vwap.update(createEvent("100.15", "3"));
        vwap.update(createEvent("100.25", "7"));

        assertEquals(
                new BigDecimal("100.220000"),
                vwap.getVwap()
        );
    }
}