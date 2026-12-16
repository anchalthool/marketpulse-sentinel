package com.marketpulse.sentinel.service;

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

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.replay.ReplayRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReplayExecutionGuardTest {

    private ReplayExecutionGuard guard;

    private UUID incidentId;

    private static final Instant START =
            Instant.parse("2026-12-15T15:30:00Z");

    @BeforeEach
    void setUp() {

        guard = new ReplayExecutionGuard();

        incidentId = UUID.randomUUID();
    }

    // -----------------------------------------
    // Semaphore initialization
    // -----------------------------------------

    @Test
    void shouldInitializeWithTwoPermits() {

        assertEquals(2, guard.availablePermits());
        assertEquals(0, guard.activeReplays());
    }

    // -----------------------------------------
    // Permit acquisition and release
    // -----------------------------------------

    @Test
    void shouldAcquireOnePermit() {

        guard.acquire();

        try {
            assertEquals(1, guard.availablePermits());
            assertEquals(1, guard.activeReplays());
        } finally {
            guard.release();
        }
    }

    @Test
    void shouldAcquireTwoPermits() {

        guard.acquire();
        guard.acquire();

        try {
            assertEquals(0, guard.availablePermits());
            assertEquals(2, guard.activeReplays());
        } finally {
            guard.release();
            guard.release();
        }
    }

    @Test
    void shouldRejectThirdAcquisition() {

        guard.acquire();
        guard.acquire();

        try {

            assertThrows(
                    ReplayCapacityExceededException.class,
                    guard::acquire
            );

            assertEquals(0, guard.availablePermits());

        } finally {

            guard.release();
            guard.release();
        }
    }

    @Test
    void shouldRestorePermitAfterRelease() {

        guard.acquire();
        guard.release();

        assertEquals(2, guard.availablePermits());
        assertEquals(0, guard.activeReplays());
    }

    // -----------------------------------------
    // Deterministic concurrency test
    // -----------------------------------------

    @Test
    void shouldRejectThirdConcurrentReplay()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch acquired =
                new CountDownLatch(2);

        CountDownLatch releaseSignal =
                new CountDownLatch(1);

        Runnable replayTask = () -> {

            guard.acquire();

            try {

                acquired.countDown();

                if (!releaseSignal.await(
                        5, TimeUnit.SECONDS)) {

                    throw new IllegalStateException(
                            "Timed out waiting for release"
                    );
                }

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                throw new IllegalStateException(exception);

            } finally {

                guard.release();
            }
        };

        try {

            Future<?> first =
                    executor.submit(replayTask);

            Future<?> second =
                    executor.submit(replayTask);

            assertTrue(
                    acquired.await(3, TimeUnit.SECONDS),
                    "Both workers must acquire permits"
            );

            assertEquals(2, guard.activeReplays());

            assertThrows(
                    ReplayCapacityExceededException.class,
                    guard::acquire
            );

            releaseSignal.countDown();

            first.get(3, TimeUnit.SECONDS);
            second.get(3, TimeUnit.SECONDS);

            assertEquals(2, guard.availablePermits());
            assertEquals(0, guard.activeReplays());

        } finally {

            releaseSignal.countDown();

            executor.shutdownNow();

            executor.awaitTermination(
                    5, TimeUnit.SECONDS
            );
        }
    }

    // -----------------------------------------
    // Event count restrictions
    // -----------------------------------------

    @Test
    void shouldAcceptIncidentWithinEventLimit() {

        MarketIncident incident =
                createIncident(10);

        assertDoesNotThrow(
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.instant(incidentId)
                )
        );
    }

    @Test
    void shouldRejectIncidentAboveEventLimit() {

        MarketIncident incident =
                mock(MarketIncident.class);

        when(incident.eventCount())
                .thenReturn(100_001);

        assertThrows(
                ReplayLimitExceededException.class,
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.instant(incidentId)
                )
        );
    }

    // -----------------------------------------
    // Scheduled duration restrictions
    // -----------------------------------------

    @Test
    void shouldAcceptInstantReplayForLongIncident() {

        MarketIncident incident =
                createIncident(120);

        assertDoesNotThrow(
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.instant(incidentId)
                )
        );
    }

    @Test
    void shouldAcceptRealTimeReplayBelowLimit() {

        MarketIncident incident =
                createIncident(20);

        assertDoesNotThrow(
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.realTime(incidentId)
                )
        );
    }

    @Test
    void shouldAcceptRealTimeReplayAtExactLimit() {

        MarketIncident incident =
                createIncident(30);

        assertDoesNotThrow(
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.realTime(incidentId)
                )
        );
    }

    @Test
    void shouldRejectRealTimeReplayAboveLimit() {

        MarketIncident incident =
                createIncident(31);

        assertThrows(
                ReplayLimitExceededException.class,
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.realTime(incidentId)
                )
        );
    }

    @Test
    void shouldAcceptAcceleratedReplayBelowLimit() {

        MarketIncident incident =
                createIncident(120);

        assertDoesNotThrow(
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.accelerated(
                                incidentId,
                                10.0
                        )
                )
        );
    }

    @Test
    void shouldAcceptAcceleratedReplayAtExactLimit() {

        MarketIncident incident =
                createIncident(120);

        assertDoesNotThrow(
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.accelerated(
                                incidentId,
                                4.0
                        )
                )
        );
    }

    @Test
    void shouldRejectAcceleratedReplayAboveLimit() {

        MarketIncident incident =
                createIncident(120);

        assertThrows(
                ReplayLimitExceededException.class,
                () -> guard.validateWorkload(
                        incident,
                        ReplayRequest.accelerated(
                                incidentId,
                                2.0
                        )
                )
        );
    }

    // -----------------------------------------
    // Test fixtures
    // -----------------------------------------

    private MarketIncident createIncident(
            long durationSeconds
    ) {

        Instant end =
                START.plusSeconds(durationSeconds);

        MarketAnomaly trigger =
                new MarketAnomaly(
                        UUID.randomUUID(),
                        AnomalyType.HIGH_LATENCY,
                        AnomalySeverity.CRITICAL,
                        "AAPL",
                        START,
                        "Test latency anomaly",
                        Map.of()
                );

        RecordedEvent first =
                new RecordedEvent(
                        1L,
                        createEvent("trade-001", START),
                        START
                );

        RecordedEvent second =
                new RecordedEvent(
                        2L,
                        createEvent("trade-002", end),
                        end
                );

        return new MarketIncident(
                incidentId,
                "AAPL",
                trigger,
                IncidentStatus.COMPLETED,
                START,
                end,
                List.of(first, second)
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