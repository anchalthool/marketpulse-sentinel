package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.config.MarketPulseProperties;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.persistence.TradeRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TradeServiceTest {

    private TradeRepository repository;

    private ObjectProvider<TradeRepository>
            repositoryProvider;

    private TradeService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {

        MarketPulseProperties properties =
                mock(MarketPulseProperties.class);

        when(properties.symbols())
                .thenReturn(Set.of("AAPL", "NVDA"));

        SymbolService symbolService =
                new SymbolService(properties);

        repository = mock(TradeRepository.class);

        repositoryProvider =
                mock(ObjectProvider.class);

        when(repositoryProvider.getObject())
                .thenReturn(repository);

        service = new TradeService(
                symbolService,
                repositoryProvider
        );
    }

    private MarketEvent createTrade() {

        Instant eventTime =
                Instant.parse("2026-12-15T15:30:00Z");

        return new MarketEvent(
                "V",
                "AAPL",
                "trade-001",
                new BigDecimal("185.25"),
                new BigDecimal("100"),
                eventTime,
                eventTime.plusMillis(25)
        );
    }

    @Test
    void shouldReturnLatestTrades() throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 100))
                .thenReturn(List.of(createTrade()));

        var response =
                service.getLatestTrades("AAPL", 100);

        assertEquals(1, response.count());
        assertEquals(100, response.limit());
        assertEquals("AAPL", response.items().getFirst().symbol());

        verify(repository)
                .findLatestBySymbol("AAPL", 100);
    }

    @Test
    void shouldMapFinancialValues() throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 10))
                .thenReturn(List.of(createTrade()));

        var trade = service.getLatestTrades("AAPL", 10)
                .items()
                .getFirst();

        assertEquals(
                new BigDecimal("185.25"),
                trade.price()
        );

        assertEquals(
                new BigDecimal("18525.00"),
                trade.notionalValue()
        );

        assertEquals(25L, trade.observedDelayMillis());
    }

    @Test
    void shouldNormalizeSymbolBeforeQuery()
            throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 10))
                .thenReturn(List.of());

        service.getLatestTrades("  aapl  ", 10);

        verify(repository)
                .findLatestBySymbol("AAPL", 10);
    }

    @Test
    void shouldReturnEmptyList() throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 100))
                .thenReturn(List.of());

        var response =
                service.getLatestTrades("AAPL", 100);

        assertEquals(0, response.count());
        assertTrue(response.items().isEmpty());
    }

    @Test
    void shouldRejectUnsupportedSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestTrades("TSLA", 100)
        );

        verifyNoInteractions(repositoryProvider);
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectZeroLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestTrades("AAPL", 0)
        );

        verifyNoInteractions(repositoryProvider);
    }

    @Test
    void shouldRejectNegativeLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestTrades("AAPL", -1)
        );

        verifyNoInteractions(repositoryProvider);
    }

    @Test
    void shouldRejectExcessiveLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestTrades("AAPL", 1001)
        );

        verifyNoInteractions(repositoryProvider);
    }

    @Test
    void shouldAcceptMaximumLimit() throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 1000))
                .thenReturn(List.of());

        var response =
                service.getLatestTrades("AAPL", 1000);

        assertEquals(1000, response.limit());

        verify(repository)
                .findLatestBySymbol("AAPL", 1000);
    }

    @Test
    void shouldPropagateDatabaseException()
            throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 100))
                .thenThrow(
                        new SQLException("Database unavailable")
                );

        assertThrows(
                SQLException.class,
                () -> service.getLatestTrades("AAPL", 100)
        );
    }

    @Test
    void shouldReturnImmutableItems() throws SQLException {

        when(repository.findLatestBySymbol("AAPL", 100))
                .thenReturn(List.of(createTrade()));

        var response =
                service.getLatestTrades("AAPL", 100);

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.items().clear()
        );
    }
}