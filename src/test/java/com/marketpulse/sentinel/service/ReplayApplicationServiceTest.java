package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.api.dto.ReplayResponse;

import com.marketpulse.sentinel.api.exception
        .ReplayCapacityExceededException;
import com.marketpulse.sentinel.api.exception
        .ReplayLimitExceededException;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.IncidentStatus;
import com.marketpulse.sentinel.incident.RecordedEvent;
import com.marketpulse.sentinel.persistence.IncidentRepository;

import com.marketpulse.sentinel.model.MarketEvent;

import com.marketpulse.sentinel.replay.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ReplayApplicationServiceTest {

    private ObjectProvider<IncidentRepository> repositoryProvider;

    private IncidentRepository repository;

    private HistoricalReplayEngine replayEngine;

    private AnomalyComparator anomalyComparator;

    private ReplayExecutionGuard executionGuard;

    private ReplayApplicationService service;

    private UUID incidentId;

    private MarketIncident incident;

    private MarketAnomaly trigger;

    private static final Instant START =
            Instant.parse("2026-12-15T15:30:00Z");

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {

        repositoryProvider = mock(ObjectProvider.class);

        repository = mock(IncidentRepository.class);

        replayEngine = mock(HistoricalReplayEngine.class);

        anomalyComparator = mock(AnomalyComparator.class);

        executionGuard = new ReplayExecutionGuard();

        when(repositoryProvider.getObject())
                .thenReturn(repository);

        service = new ReplayApplicationService(
                repositoryProvider,
                new ReplayRequestValidator(),
                executionGuard,
                replayEngine,
                anomalyComparator
        );

        incidentId = UUID.randomUUID();

        trigger = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                "AAPL",
                START,
                "Test latency anomaly",
                Map.of()
        );

        incident = createIncident(
                IncidentStatus.COMPLETED,
                10
        );
    }

    // -----------------------------------------
    // Successful execution
    // -----------------------------------------

    @Test
    void shouldSuccessfullyReplayIncident()
            throws SQLException {

        prepareSuccessfulReplay();

        ReplayResponse response = service.replay(
                incidentId,
                new ReplayRequestDto("INSTANT", null)
        );

        assertEquals(incidentId, response.incidentId());
        assertEquals("AAPL", response.symbol());
        assertEquals("INSTANT", response.mode());
        assertEquals("COMPLETED", response.status());

        assertEquals(2L, response.totalEvents());
        assertEquals(2L, response.processedEvents());
        assertEquals(0L, response.failedEvents());

        assertEquals(
                100.0,
                response.successRate(),
                0.001
        );

        assertTrue(response.originalAnomalyReproduced());
        assertTrue(response.exactMatch());

        assertEquals(
                "EXACT_MATCH",
                response.matchLevel()
        );

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldRetrieveIncidentOnlyOnce()
            throws SQLException {

        prepareSuccessfulReplay();

        service.replay(
                incidentId,
                new ReplayRequestDto("INSTANT", null)
        );

        verify(repository, times(1))
                .findById(incidentId);
    }

    @Test
    void shouldExecuteDependenciesInCorrectOrder()
            throws SQLException {

        prepareSuccessfulReplay();

        service.replay(
                incidentId,
                new ReplayRequestDto("INSTANT", null)
        );

        var ordered = inOrder(
                repository,
                replayEngine,
                anomalyComparator
        );

        ordered.verify(repository)
                .findById(incidentId);

        ordered.verify(replayEngine)
                .replay(
                        eq(incident),
                        any(ReplayRequest.class)
                );

        ordered.verify(anomalyComparator)
                .compare(any(ReplayResult.class));
    }

    @Test
    void shouldHoldPermitDuringReplay()
            throws SQLException {

        prepareSuccessfulReplay();

        when(replayEngine.replay(
                eq(incident),
                any(ReplayRequest.class)
        )).thenAnswer(invocation -> {

            assertEquals(
                    1,
                    executionGuard.activeReplays()
            );

            assertEquals(
                    1,
                    executionGuard.availablePermits()
            );

            return createReplayResult();
        });

        service.replay(
                incidentId,
                new ReplayRequestDto("INSTANT", null)
        );

        assertEquals(
                0,
                executionGuard.activeReplays()
        );
    }

    // -----------------------------------------
    // Request validation
    // -----------------------------------------

    @Test
    void shouldRejectInvalidRequestBeforeDatabaseAccess() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("FAST", null)
                )
        );

        verifyNoInteractions(repository);
        verifyNoInteractions(replayEngine);
        verifyNoInteractions(anomalyComparator);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldRejectMissingAcceleratedMultiplier() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto(
                                "ACCELERATED",
                                null
                        )
                )
        );

        verifyNoInteractions(repository);
        verifyNoInteractions(replayEngine);

        assertEquals(2, executionGuard.availablePermits());
    }

    // -----------------------------------------
    // Incident validation
    // -----------------------------------------

    @Test
    void shouldRejectMissingIncident()
            throws SQLException {

        when(repository.findById(incidentId))
                .thenReturn(Optional.empty());

        assertThrows(
                IncidentNotFoundException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        verifyNoInteractions(replayEngine);
        verifyNoInteractions(anomalyComparator);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldRejectRecordingIncident()
            throws SQLException {

        MarketIncident recordingIncident =
                createIncident(
                        IncidentStatus.RECORDING,
                        10
                );

        when(repository.findById(incidentId))
                .thenReturn(Optional.of(recordingIncident));

        assertThrows(
                IllegalStateException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        verifyNoInteractions(replayEngine);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldRejectFailedIncident()
            throws SQLException {

        MarketIncident failedIncident =
                createIncident(
                        IncidentStatus.FAILED,
                        10
                );

        when(repository.findById(incidentId))
                .thenReturn(Optional.of(failedIncident));

        assertThrows(
                IllegalStateException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        verifyNoInteractions(replayEngine);

        assertEquals(2, executionGuard.availablePermits());
    }

    // -----------------------------------------
    // Workload protection
    // -----------------------------------------

    @Test
    void shouldRejectExcessiveScheduledDuration()
            throws SQLException {

        MarketIncident longIncident =
                createIncident(
                        IncidentStatus.COMPLETED,
                        120
                );

        when(repository.findById(incidentId))
                .thenReturn(Optional.of(longIncident));

        assertThrows(
                ReplayLimitExceededException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("REAL_TIME", null)
                )
        );

        verifyNoInteractions(replayEngine);
        verifyNoInteractions(anomalyComparator);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldRejectRequestWhenCapacityIsExhausted() {

        executionGuard.acquire();
        executionGuard.acquire();

        try {

            assertThrows(
                    ReplayCapacityExceededException.class,
                    () -> service.replay(
                            incidentId,
                            new ReplayRequestDto(
                                    "INSTANT",
                                    null
                            )
                    )
            );

            verifyNoInteractions(repository);
            verifyNoInteractions(replayEngine);

            assertEquals(
                    0,
                    executionGuard.availablePermits()
            );

        } finally {

            executionGuard.release();
            executionGuard.release();
        }

        assertEquals(2, executionGuard.availablePermits());
    }

    // -----------------------------------------
    // Exception handling and resource cleanup
    // -----------------------------------------

    @Test
    void shouldReleasePermitAfterDatabaseFailure()
            throws SQLException {

        SQLException databaseFailure =
                new SQLException(
                        "Database unavailable",
                        "08006"
                );

        when(repository.findById(incidentId))
                .thenThrow(databaseFailure);

        SQLException actual = assertThrows(
                SQLException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        assertSame(databaseFailure, actual);

        verifyNoInteractions(replayEngine);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldReleasePermitAfterRepositoryProviderFailure() {

        when(repositoryProvider.getObject())
                .thenThrow(
                        new IllegalStateException(
                                "Repository unavailable"
                        )
                );

        assertThrows(
                IllegalStateException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        verifyNoInteractions(repository);
        verifyNoInteractions(replayEngine);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldReleasePermitAfterReplayEngineFailure()
            throws SQLException {

        when(repository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(replayEngine.replay(
                eq(incident),
                any(ReplayRequest.class)
        )).thenThrow(
                new IllegalStateException("Replay failed")
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        verifyNoInteractions(anomalyComparator);

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldReleasePermitAfterComparisonFailure()
            throws SQLException {

        prepareSuccessfulReplay();

        when(anomalyComparator.compare(
                any(ReplayResult.class)
        )).thenThrow(
                new IllegalStateException("Comparison failed")
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        assertEquals(2, executionGuard.availablePermits());
    }

    @Test
    void shouldAcceptNewReplayAfterPreviousFailure()
            throws SQLException {

        when(repository.findById(incidentId))
                .thenThrow(new SQLException("Temporary failure"))
                .thenReturn(Optional.of(incident));

        when(replayEngine.replay(
                eq(incident),
                any(ReplayRequest.class)
        )).thenReturn(createReplayResult());

        when(anomalyComparator.compare(
                any(ReplayResult.class)
        )).thenReturn(createComparisonResult());

        assertThrows(
                SQLException.class,
                () -> service.replay(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                )
        );

        assertEquals(2, executionGuard.availablePermits());

        ReplayResponse response = service.replay(
                incidentId,
                new ReplayRequestDto("INSTANT", null)
        );

        assertEquals("COMPLETED", response.status());

        assertEquals(2, executionGuard.availablePermits());

        verify(repository, times(2))
                .findById(incidentId);
    }

    // -----------------------------------------
    // Test fixtures
    // -----------------------------------------

    private void prepareSuccessfulReplay()
            throws SQLException {

        when(repository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(replayEngine.replay(
                eq(incident),
                any(ReplayRequest.class)
        )).thenReturn(createReplayResult());

        when(anomalyComparator.compare(
                any(ReplayResult.class)
        )).thenReturn(createComparisonResult());
    }

    private ReplayResult createReplayResult() {

        ReplayedAnomaly detectedAnomaly =
                new ReplayedAnomaly(
                        1L,
                        START,
                        trigger
                );

        return new ReplayResult(
                UUID.randomUUID(),
                incidentId,
                "AAPL",
                ReplayMode.INSTANT,
                ReplayStatus.COMPLETED,
                START,
                START.plusMillis(100),
                Duration.ofMillis(100),
                2L,
                2L,
                0L,
                trigger,
                List.of(detectedAnomaly)
        );
    }

    private AnomalyComparisonResult createComparisonResult() {

        return new AnomalyComparisonResult(
                trigger,
                Optional.of(
                        new ReplayedAnomaly(
                                1L,
                                START,
                                trigger
                        )
                ),
                AnomalyMatchLevel.EXACT_MATCH,
                List.of(),
                1
        );
    }

    private MarketIncident createIncident(
            IncidentStatus status,
            long durationSeconds
    ) {

        Instant end =
                START.plusSeconds(durationSeconds);

        return new MarketIncident(
                incidentId,
                "AAPL",
                trigger,
                status,
                START,
                end,
                List.of(
                        new RecordedEvent(
                                1L,
                                createEvent("trade-001", START),
                                START
                        ),
                        new RecordedEvent(
                                2L,
                                createEvent("trade-002", end),
                                end
                        )
                )
        );
    }

    private MarketEvent createEvent(
            String tradeId,
            Instant timestamp
    ) {

        return new MarketEvent(
                "V",
                "AAPL",
                tradeId,
                new BigDecimal("185.25"),
                new BigDecimal("100"),
                timestamp,
                timestamp
        );
    }
}