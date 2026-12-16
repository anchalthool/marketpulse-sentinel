package com.marketpulse.sentinel.anomaly;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class MarketSessionTest {

    private final MarketSession marketSession =
        new MarketSession();

    private boolean isOpen(String timestamp) {

        return marketSession.isRegularSession(
            Instant.parse(timestamp)
        );
    }

    @Test
    void shouldDetectOpenMarketDuringWinter() {

        assertTrue(
            isOpen("2026-12-15T15:00:00Z")
        );
    }

    @Test
    void shouldDetectOpenMarketDuringSummer() {

        assertTrue(
            isOpen("2026-07-15T14:00:00Z")
        );
    }

    @Test
    void shouldBeClosedBeforeWinterOpening() {

        assertFalse(
            isOpen("2026-12-15T14:29:59Z")
        );
    }

    @Test
    void shouldBeOpenAtWinterOpening() {

        assertTrue(
            isOpen("2026-12-15T14:30:00Z")
        );
    }

    @Test
    void shouldBeOpenBeforeWinterClosing() {

        assertTrue(
            isOpen("2026-12-15T20:59:59Z")
        );
    }

    @Test
    void shouldBeClosedAtWinterClosing() {

        assertFalse(
            isOpen("2026-12-15T21:00:00Z")
        );
    }

    @Test
    void shouldBeClosedBeforeSummerOpening() {

        assertFalse(
            isOpen("2026-07-15T13:29:59Z")
        );
    }

    @Test
    void shouldBeOpenAtSummerOpening() {

        assertTrue(
            isOpen("2026-07-15T13:30:00Z")
        );
    }

    @Test
    void shouldBeOpenBeforeSummerClosing() {

        assertTrue(
            isOpen("2026-07-15T19:59:59Z")
        );
    }

    @Test
    void shouldBeClosedAtSummerClosing() {

        assertFalse(
            isOpen("2026-07-15T20:00:00Z")
        );
    }

    @Test
    void shouldBeClosedOnSaturday() {

        assertFalse(
            isOpen("2026-12-19T15:00:00Z")
        );
    }

    @Test
    void shouldBeClosedOnSunday() {

        assertFalse(
            isOpen("2026-12-20T15:00:00Z")
        );
    }

    @Test
    void shouldBeClosedDuringExtendedHours() {

        assertFalse(
            isOpen("2026-12-15T23:00:00Z")
        );
    }
}