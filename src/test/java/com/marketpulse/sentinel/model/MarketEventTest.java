package com.marketpulse.sentinel.model;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class MarketEventTest {

    private MarketEvent createEvent(String price, String quantity) {
        return new MarketEvent(
            "COINBASE",
            "BTC-USD",
            "12345",
            new BigDecimal(price),
            new BigDecimal(quantity),
            Instant.parse("2026-12-15T12:00:00.100Z"),
            Instant.parse("2026-12-15T12:00:00.150Z")
        );
    }

    @Test
    void shouldCalculateNotionalValue() {
        MarketEvent event = createEvent("95000", "0.025");

        assertEquals(
            0,
            new BigDecimal("2375").compareTo(event.notionalValue())
        );
    }

    @Test
    void shouldCalculateObservedDelay() {
        MarketEvent event = createEvent("95000", "0.025");

        assertEquals(50L, event.observedDelayMillis());
    }

    @Test
    void shouldRejectNegativePrice() {
        assertThrows(
            IllegalArgumentException.class,
            () -> createEvent("-100", "0.025")
        );
    }

    @Test
    void shouldRejectZeroPrice() {
        assertThrows(
            IllegalArgumentException.class,
            () -> createEvent("0", "0.025")
        );
    }

    @Test
    void shouldRejectNegativeQuantity() {
        assertThrows(
            IllegalArgumentException.class,
            () -> createEvent("95000", "-1")
        );
    }

    @Test
    void shouldRejectZeroQuantity() {
        assertThrows(
            IllegalArgumentException.class,
            () -> createEvent("95000", "0")
        );
    }
}