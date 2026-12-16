package com.marketpulse.sentinel.analytics;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsRegistryTest {

    private AnalyticsSnapshot snapshot(
            String symbol,
            long tradeCount
    ) {

        Instant now = Instant.now();

        return new AnalyticsSnapshot(
                symbol,
                new BigDecimal("190"),
                tradeCount,
                null,
                null,
                null,
                new BigDecimal("190"),
                BigDecimal.TEN.multiply(
                        BigDecimal.valueOf(tradeCount)
                ),
                null,
                new BigDecimal("190"),
                new BigDecimal("190"),
                BigDecimal.ZERO,
                now,
                now
        );
    }

    @Test
    void shouldInitiallyBeEmpty() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        assertTrue(registry.isEmpty());
        assertEquals(0, registry.size());
    }

    @Test
    void shouldPublishAndRetrieveSnapshot() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        AnalyticsSnapshot snapshot =
                snapshot("AAPL", 1);

        registry.publish(snapshot);

        assertEquals(
                snapshot,
                registry.getSnapshot("AAPL").orElseThrow()
        );
    }

    @Test
    void shouldReplacePreviousSnapshot() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        registry.publish(snapshot("AAPL", 1));
        registry.publish(snapshot("AAPL", 2));

        assertEquals(1, registry.size());

        assertEquals(
                2,
                registry.getSnapshot("AAPL")
                        .orElseThrow()
                        .tradeCount()
        );
    }

    @Test
    void shouldReturnEmptyForUnknownSymbol() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        assertTrue(
                registry.getSnapshot("UNKNOWN").isEmpty()
        );
    }

    @Test
    void shouldStoreMultipleSymbols() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        registry.publish(snapshot("AAPL", 1));
        registry.publish(snapshot("NVDA", 1));
        registry.publish(snapshot("MSFT", 1));

        assertEquals(3, registry.size());

        assertEquals(
                Set.of("AAPL", "NVDA", "MSFT"),
                registry.getSymbols()
        );
    }

    @Test
    void shouldReturnSnapshotsSortedBySymbol() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        registry.publish(snapshot("NVDA", 1));
        registry.publish(snapshot("AAPL", 1));
        registry.publish(snapshot("GS", 1));

        List<String> symbols =
                registry.getAllSnapshots()
                        .stream()
                        .map(AnalyticsSnapshot::symbol)
                        .toList();

        assertEquals(
                List.of("AAPL", "GS", "NVDA"),
                symbols
        );
    }

    @Test
    void shouldReturnUnmodifiableSnapshotList() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        registry.publish(snapshot("AAPL", 1));

        assertThrows(
                UnsupportedOperationException.class,
                () -> registry.getAllSnapshots().clear()
        );
    }

    @Test
    void shouldRejectNullSnapshot() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        assertThrows(
                NullPointerException.class,
                () -> registry.publish(null)
        );
    }

    @Test
    void shouldCheckSymbolExistence() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        registry.publish(snapshot("AAPL", 1));

        assertTrue(registry.containsSymbol("AAPL"));
        assertFalse(registry.containsSymbol("NVDA"));
    }

    @Test
    void shouldClearRegistry() {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        registry.publish(snapshot("AAPL", 1));
        registry.publish(snapshot("NVDA", 1));

        registry.clear();

        assertTrue(registry.isEmpty());
        assertEquals(0, registry.size());
    }
}