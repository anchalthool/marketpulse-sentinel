package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.config.MarketPulseProperties;
import com.marketpulse.sentinel.api.dto.SymbolResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SymbolServiceTest {

    private SymbolService service;

    @BeforeEach
    void setUp() {

        MarketPulseProperties properties =
                mock(MarketPulseProperties.class);

        when(properties.symbols())
                .thenReturn(Set.of(
                        "AAPL", "NVDA", "GS", "MSFT", "JPM"
                ));

        service = new SymbolService(properties);
    }

    @Test
    void shouldReturnSortedSymbols() {

        var symbols = service.getSymbols()
                .stream()
                .map(SymbolResponse::symbol)
                .toList();

        assertEquals(
                java.util.List.of(
                        "AAPL", "GS", "JPM", "MSFT", "NVDA"
                ),
                symbols
        );
    }

    @Test
    void shouldNormalizeLowercaseSymbol() {

        assertEquals(
                "AAPL",
                service.normalize("aapl")
        );
    }

    @Test
    void shouldRemoveWhitespace() {

        assertEquals(
                "NVDA",
                service.normalize("  nvda  ")
        );
    }

    @Test
    void shouldRecognizeSupportedSymbol() {

        assertTrue(service.isSupported("GS"));
    }

    @Test
    void shouldRecognizeUnsupportedSymbol() {

        assertFalse(service.isSupported("TSLA"));
    }

    @Test
    void shouldRejectUnsupportedSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.requireSupported("TSLA")
        );
    }

    @Test
    void shouldRejectEmptySymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.normalize("")
        );
    }

    @Test
    void shouldRejectNullSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.normalize(null)
        );
    }

    @Test
    void shouldReturnNormalizedSupportedSymbol() {

        assertEquals(
                "JPM",
                service.requireSupported("  jpm ")
        );
    }
}