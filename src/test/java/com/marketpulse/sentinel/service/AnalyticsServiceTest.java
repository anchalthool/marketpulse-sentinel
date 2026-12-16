package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.analytics.AnalyticsSnapshot;
import com.marketpulse.sentinel.config.MarketPulseProperties;
import com.marketpulse.sentinel.api.dto.AnalyticsResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalyticsServiceTest {

    private AnalyticsRegistry registry;

    private AnalyticsService service;

    @BeforeEach
    void setUp() {

        MarketPulseProperties properties =
                mock(MarketPulseProperties.class);

        when(properties.symbols())
                .thenReturn(Set.of(
                        "AAPL", "NVDA", "GS", "MSFT", "JPM"
                ));

        registry = new AnalyticsRegistry();

        SymbolService symbolService =
                new SymbolService(properties);

        service = new AnalyticsService(
                registry,
                symbolService
        );
    }

    private AnalyticsSnapshot createSnapshot(
            String symbol,
            String price,
            long tradeCount
    ) {

        Instant time =
                Instant.parse("2026-12-16T15:30:00Z");

        return new AnalyticsSnapshot(
                symbol,
                new BigDecimal(price),
                tradeCount,
                null,
                null,
                null,
                new BigDecimal(price),
                new BigDecimal("1000"),
                null,
                new BigDecimal(price),
                new BigDecimal(price),
                BigDecimal.ZERO,
                time,
                time.plusMillis(10)
        );
    }

    @Test
    void shouldReturnEmptyAnalyticsInitially() {

        assertTrue(
                service.getAllAnalytics().isEmpty()
        );
    }

    @Test
    void shouldReturnSingleStockAnalytics() {

        registry.publish(
                createSnapshot("AAPL", "185.25", 10)
        );

        var result = service.getAnalytics("AAPL");

        assertTrue(result.isPresent());

        assertEquals(
                "AAPL",
                result.orElseThrow().symbol()
        );

        assertEquals(
                new BigDecimal("185.25"),
                result.orElseThrow().lastPrice()
        );
    }

    @Test
    void shouldNormalizeLowercaseSymbol() {

        registry.publish(
                createSnapshot("AAPL", "185.25", 10)
        );

        assertTrue(
                service.getAnalytics("aapl").isPresent()
        );
    }

    @Test
    void shouldNormalizeWhitespace() {

        registry.publish(
                createSnapshot("NVDA", "142.50", 10)
        );

        assertTrue(
                service.getAnalytics("  nvda  ")
                        .isPresent()
        );
    }

    @Test
    void shouldReturnEmptyForMissingSnapshot() {

        assertTrue(
                service.getAnalytics("MSFT").isEmpty()
        );
    }

    @Test
    void shouldRejectUnsupportedSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getAnalytics("TSLA")
        );
    }

    @Test
    void shouldReturnAllSnapshotsInSortedOrder() {

        registry.publish(
                createSnapshot("NVDA", "142.50", 10)
        );

        registry.publish(
                createSnapshot("AAPL", "185.25", 20)
        );

        registry.publish(
                createSnapshot("GS", "585.30", 30)
        );

        List<String> symbols =
                service.getAllAnalytics()
                        .stream()
                        .map(AnalyticsResponse::symbol)
                        .toList();

        assertEquals(
                List.of("AAPL", "GS", "NVDA"),
                symbols
        );
    }

    @Test
    void shouldReturnLatestPublishedSnapshot() {

        registry.publish(
                createSnapshot("AAPL", "185.25", 10)
        );

        registry.publish(
                createSnapshot("AAPL", "186.00", 11)
        );

        var response = service.getAnalytics("AAPL")
                .orElseThrow();

        assertEquals(
                new BigDecimal("186.00"),
                response.lastPrice()
        );

        assertEquals(11L, response.tradeCount());
    }

    @Test
    void shouldPreserveUnavailableIndicators() {

        registry.publish(
                createSnapshot("AAPL", "185.25", 10)
        );

        var response = service.getAnalytics("AAPL")
                .orElseThrow();

        assertNull(response.sma20());
        assertNull(response.sma50());
        assertNull(response.sma200());
        assertNull(response.volatility());

        assertEquals(
                new BigDecimal("185.25"),
                response.vwap()
        );
    }

    @Test
    void shouldReturnImmutableAnalyticsList() {

        registry.publish(
                createSnapshot("AAPL", "185.25", 10)
        );

        var response = service.getAllAnalytics();

        assertThrows(
                UnsupportedOperationException.class,
                response::clear
        );
    }
}