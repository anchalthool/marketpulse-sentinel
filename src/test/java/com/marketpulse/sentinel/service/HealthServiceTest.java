package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;
import com.marketpulse.sentinel.config.MarketPulseProperties;
import com.marketpulse.sentinel.api.dto.FeedHealthResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HealthServiceTest {

    private FeedHealthMonitor healthMonitor;
    private HealthService service;

    @BeforeEach
    void setUp() {

        MarketPulseProperties properties =
                mock(MarketPulseProperties.class);

        when(properties.symbols()).thenReturn(
                Set.of("AAPL", "NVDA", "MSFT", "GS", "JPM")
        );

        SymbolService symbolService =
                new SymbolService(properties);

        healthMonitor = new FeedHealthMonitor(3, 5);

        service = new HealthService(
                healthMonitor,
                symbolService
        );
    }

    @Test
    void shouldReturnAllConfiguredSymbols() {

        assertEquals(
                5,
                service.getAllHealth().size()
        );
    }

    @Test
    void shouldReturnSymbolsInSortedOrder() {

        List<String> symbols = service.getAllHealth()
                .stream()
                .map(FeedHealthResponse::symbol)
                .toList();

        assertEquals(
                List.of("AAPL", "GS", "JPM", "MSFT", "NVDA"),
                symbols
        );
    }

    @Test
    void shouldReturnDefaultHealth() {

        FeedHealthResponse response =
                service.getHealth("AAPL");

        assertEquals("AAPL", response.symbol());

        assertEquals("HEALTHY", response.health());
    }

    @Test
    void shouldNormalizeLowercaseSymbol() {

        assertEquals(
                "AAPL",
                service.getHealth("aapl").symbol()
        );
    }

    @Test
    void shouldTrimWhitespace() {

        assertEquals(
                "NVDA",
                service.getHealth("  nvda  ").symbol()
        );
    }

    @Test
    void shouldRejectUnsupportedSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getHealth("INVALID")
        );
    }

    @Test
    void shouldRejectBlankSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getHealth(" ")
        );
    }

    @Test
    void shouldRejectNullSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getHealth(null)
        );
    }

    @Test
    void shouldReturnImmutableList() {

        List<FeedHealthResponse> response =
                service.getAllHealth();

        assertThrows(
                UnsupportedOperationException.class,
                response::clear
        );
    }
}