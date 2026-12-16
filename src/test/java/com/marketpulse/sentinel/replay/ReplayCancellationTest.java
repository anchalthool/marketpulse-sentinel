package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.*;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class ReplayCancellationTest {

    private final HistoricalReplayEngine engine =
            new HistoricalReplayEngine();

    @Test
    void cancelsBeforeProcessing() {

        MarketIncident incident = sample();

        try {

            Thread.currentThread().interrupt();

            ReplayResult result = engine.replay(
                    incident,
                    ReplayRequest.instant(
                            incident.incidentId())
            );

            assertEquals(
                    ReplayStatus.CANCELLED,
                    result.status()
            );

            assertEquals(0, result.processedEvents());

            assertEquals(0, result.failedEvents());

            assertTrue(
                    Thread.currentThread().isInterrupted()
            );

        } finally {

            Thread.interrupted();
        }
    }

    @Test
    void cancelsWhileWaiting() throws InterruptedException {

        MarketIncident incident = incident(
                List.of(
                        recorded(1, 0),
                        recorded(2, 60_000)
                ),
                IncidentStatus.COMPLETED
        );

        AtomicReference<ReplayResult> resultRef =
                new AtomicReference<>();

        Thread worker = new Thread(() -> {

            resultRef.set(
                    engine.replay(
                            incident,
                            ReplayRequest.realTime(
                                    incident.incidentId())
                    )
            );
        });

        worker.setDaemon(true);
        worker.start();

        try {

            long deadline =
                    System.nanoTime() + 5_000_000_000L;

            while (worker.getState()
                    != Thread.State.TIMED_WAITING
                    && worker.isAlive()
                    && System.nanoTime() - deadline < 0) {

                Thread.sleep(5);
            }

            assertEquals(
                    Thread.State.TIMED_WAITING,
                    worker.getState()
            );

            worker.interrupt();

            worker.join(2000);

            assertFalse(worker.isAlive());

            ReplayResult result = resultRef.get();

            assertNotNull(result);

            assertEquals(
                    ReplayStatus.CANCELLED,
                    result.status()
            );

            assertEquals(1, result.processedEvents());

            assertEquals(0, result.failedEvents());

            assertEquals(2, result.totalEvents());

        } finally {

            worker.interrupt();
            worker.join(2000);
        }
    }

    @Test
    void cancellationDoesNotAffectFutureReplay() {

        MarketIncident incident = sample();

        try {

            Thread.currentThread().interrupt();

            ReplayResult cancelled = engine.replay(
                    incident,
                    ReplayRequest.instant(
                            incident.incidentId())
            );

            assertEquals(
                    ReplayStatus.CANCELLED,
                    cancelled.status()
            );

        } finally {

            Thread.interrupted();
        }

        ReplayResult completed = engine.replay(
                incident,
                ReplayRequest.instant(
                        incident.incidentId())
        );

        assertEquals(
                ReplayStatus.COMPLETED,
                completed.status()
        );

        assertEquals(4, completed.processedEvents());

        assertEquals(2, completed.anomalyCount());
    }
}