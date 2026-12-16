package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.IncidentStatus;
import com.marketpulse.sentinel.incident.RecordedEvent;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.config.MarketPulseProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IncidentServiceTest {

    private IncidentRepository repository;

    private ObjectProvider<IncidentRepository> provider;

    private IncidentService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {

        repository = mock(IncidentRepository.class);

        provider = mock(ObjectProvider.class);

        when(provider.getObject()).thenReturn(repository);

        MarketPulseProperties properties =
                mock(MarketPulseProperties.class);

        when(properties.symbols()).thenReturn(
                Set.of("AAPL", "NVDA", "MSFT", "GS", "JPM")
        );

        service = new IncidentService(
                provider,
                new SymbolService(properties)
        );
    }

    private MarketIncident createIncident(String symbol) {

        Instant time =
                Instant.parse("2026-12-16T15:30:00Z");

        MarketEvent event = new MarketEvent(
                "V",
                symbol,
                "trade-001",
                new BigDecimal("195.75"),
                new BigDecimal("100"),
                time,
                time.plusMillis(25)
        );

        MarketAnomaly anomaly = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.PRICE_SPIKE,
                AnomalySeverity.CRITICAL,
                symbol,
                time.plusMillis(25),
                "Test price anomaly",
                Map.of()
        );

        RecordedEvent recordedEvent = new RecordedEvent(
                1L,
                event,
                time.plusMillis(25)
        );

        return new MarketIncident(
                UUID.randomUUID(),
                symbol,
                anomaly,
                IncidentStatus.COMPLETED,
                time.minusSeconds(60),
                time.plusSeconds(60),
                List.of(recordedEvent)
        );
    }

    @Test
    void shouldReturnLatestIncidents() throws SQLException {

        when(repository.findLatest(20)).thenReturn(
                List.of(
                        createIncident("AAPL"),
                        createIncident("NVDA")
                )
        );

        var response = service.getLatestIncidents(20);

        assertEquals(2, response.count());
        assertEquals(20, response.limit());

        assertEquals(
                "AAPL",
                response.items().getFirst().symbol()
        );
    }

    @Test
    void shouldReturnEmptyIncidentList() throws SQLException {

        when(repository.findLatest(20))
                .thenReturn(List.of());

        var response = service.getLatestIncidents(20);

        assertEquals(0, response.count());
        assertTrue(response.items().isEmpty());
    }

    @Test
    void shouldMapIncidentSummary() throws SQLException {

        MarketIncident incident = createIncident("AAPL");

        when(repository.findLatest(20))
                .thenReturn(List.of(incident));

        var summary = service.getLatestIncidents(20)
                .items()
                .getFirst();

        assertEquals(
                incident.incidentId(),
                summary.incidentId()
        );

        assertEquals("PRICE_SPIKE", summary.triggerType());
        assertEquals("CRITICAL", summary.severity());
        assertEquals("COMPLETED", summary.status());
        assertEquals(1, summary.eventCount());
    }

    @Test
    void shouldReturnIncidentDetails() throws SQLException {

        MarketIncident incident = createIncident("AAPL");

        when(repository.findById(incident.incidentId()))
                .thenReturn(Optional.of(incident));

        var response = service.getIncident(
                incident.incidentId()
        ).orElseThrow();

        assertEquals(
                incident.incidentId(),
                response.incidentId()
        );

        assertEquals(1, response.eventCount());
        assertEquals(1, response.events().size());

        assertEquals(
                "PRICE_SPIKE",
                response.trigger().type()
        );
    }

    @Test
    void shouldMapRecordedTrade() throws SQLException {

        MarketIncident incident = createIncident("AAPL");

        when(repository.findById(incident.incidentId()))
                .thenReturn(Optional.of(incident));

        var response = service.getIncident(
                incident.incidentId()
        ).orElseThrow();

        var recordedEvent = response.events().getFirst();

        assertEquals(1L, recordedEvent.sequence());

        assertEquals(
                new BigDecimal("195.75"),
                recordedEvent.event().price()
        );

        assertEquals(
                new BigDecimal("19575.00"),
                recordedEvent.event().notionalValue()
        );

        assertEquals(
                25L,
                recordedEvent.event().observedDelayMillis()
        );
    }

    @Test
    void shouldReturnEmptyForMissingIncident()
            throws SQLException {

        UUID id = UUID.randomUUID();

        when(repository.findById(id))
                .thenReturn(Optional.empty());

        assertTrue(service.getIncident(id).isEmpty());
    }

    @Test
    void shouldRejectNullIncidentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getIncident(null)
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldFilterBySymbol() throws SQLException {

        when(repository.findBySymbol("AAPL", 20))
                .thenReturn(
                        List.of(createIncident("AAPL"))
                );

        var response =
                service.getIncidentsBySymbol("AAPL", 20);

        assertEquals(1, response.count());

        verify(repository).findBySymbol("AAPL", 20);
    }

    @Test
    void shouldNormalizeSymbol() throws SQLException {

        when(repository.findBySymbol("NVDA", 10))
                .thenReturn(List.of());

        service.getIncidentsBySymbol("  nvda  ", 10);

        verify(repository).findBySymbol("NVDA", 10);
    }

    @Test
    void shouldRejectUnsupportedSymbol() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getIncidentsBySymbol(
                        "INVALID", 20
                )
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldFilterByAnomalyType() throws SQLException {

        when(repository.findByAnomalyType(
                AnomalyType.PRICE_SPIKE, 20
        )).thenReturn(
                List.of(createIncident("AAPL"))
        );

        var response = service.getIncidentsByAnomalyType(
                "PRICE_SPIKE", 20
        );

        assertEquals(1, response.count());

        verify(repository).findByAnomalyType(
                AnomalyType.PRICE_SPIKE, 20
        );
    }

    @Test
    void shouldNormalizeAnomalyType() throws SQLException {

        when(repository.findByAnomalyType(
                AnomalyType.HIGH_LATENCY, 10
        )).thenReturn(List.of());

        service.getIncidentsByAnomalyType(
                "  high_latency  ", 10
        );

        verify(repository).findByAnomalyType(
                AnomalyType.HIGH_LATENCY, 10
        );
    }

    @Test
    void shouldRejectInvalidAnomalyType() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getIncidentsByAnomalyType(
                        "INVALID", 20
                )
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldRejectBlankAnomalyType() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getIncidentsByAnomalyType(
                        " ", 20
                )
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldRejectZeroLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestIncidents(0)
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldRejectNegativeLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestIncidents(-1)
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldRejectExcessiveLimit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getLatestIncidents(101)
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldAcceptMaximumLimit() throws SQLException {

        when(repository.findLatest(100))
                .thenReturn(List.of());

        var response = service.getLatestIncidents(100);

        assertEquals(100, response.limit());

        verify(repository).findLatest(100);
    }

    @Test
    void shouldValidateLimitForFilteredRequests() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getIncidentsBySymbol(
                        "AAPL", 101
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getIncidentsByAnomalyType(
                        "PRICE_SPIKE", 0
                )
        );

        verifyNoInteractions(provider, repository);
    }

    @Test
    void shouldPropagateDatabaseException()
            throws SQLException {

        when(repository.findLatest(20))
                .thenThrow(
                        new SQLException("Database unavailable")
                );

        assertThrows(
                SQLException.class,
                () -> service.getLatestIncidents(20)
        );
    }

    @Test
    void shouldReturnImmutableIncidentList()
            throws SQLException {

        when(repository.findLatest(20))
                .thenReturn(
                        List.of(createIncident("AAPL"))
                );

        var response = service.getLatestIncidents(20);

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.items().clear()
        );
    }
}