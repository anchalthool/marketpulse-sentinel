package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class HistoricalReplayEngineTest {

    private final HistoricalReplayEngine engine =
            new HistoricalReplayEngine();

    private ReplayResult run(MarketIncident incident) {

        return engine.replay(
                incident,
                ReplayRequest.instant(incident.incidentId())
        );
    }

    @Test
    void completes() {

        assertEquals(
                ReplayStatus.COMPLETED,
                run(sample()).status()
        );
    }

    @Test
    void countsEvents() {

        ReplayResult result = run(sample());

        assertEquals(4, result.totalEvents());
        assertEquals(4, result.processedEvents());
        assertEquals(0, result.failedEvents());
    }

    @Test
    void detectsLatency() {

        assertTrue(
                run(sample()).detectedAnomalies()
                        .stream()
                        .anyMatch(a ->
                                a.eventSequence() == 2
                                && a.anomaly().type()
                                == AnomalyType.HIGH_LATENCY)
        );
    }

    @Test
    void detectsDuplicate() {

        assertTrue(
                run(sample()).detectedAnomalies()
                        .stream()
                        .anyMatch(a ->
                                a.eventSequence() == 3
                                && a.anomaly().type()
                                == AnomalyType.DUPLICATE_TRADE)
        );
    }

    @Test
    void isolatesRuns() {

        MarketIncident incident = sample();

        ReplayResult first = run(incident);
        ReplayResult second = run(incident);

        assertEquals(2, first.anomalyCount());
        assertEquals(2, second.anomalyCount());

        assertNotEquals(
                first.replayId(),
                second.replayId()
        );
    }

    @Test
    void emptyIncident() {

        assertEquals(
                0,
                run(incident(
                        List.of(),
                        IncidentStatus.COMPLETED
                )).processedEvents()
        );
    }

    @Test
    void rejectsWrongId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.replay(
                        sample(),
                        ReplayRequest.instant(UUID.randomUUID())
                )
        );
    }

    @Test
    void rejectsActive() {

        assertThrows(
                IllegalArgumentException.class,
                () -> run(incident(
                        List.of(),
                        IncidentStatus.RECORDING
                ))
        );
    }
    @Test
void supportsAcceleratedReplay() {

    MarketIncident incident = sample();

    ReplayResult result = engine.replay(
            incident,
            ReplayRequest.accelerated(
                    incident.incidentId(),
                    1000.0
            )
    );

    assertEquals(
            ReplayStatus.COMPLETED,
            result.status()
    );

    assertEquals(
            ReplayMode.ACCELERATED,
            result.mode()
    );

    assertEquals(4, result.processedEvents());

    assertEquals(2, result.anomalyCount());
}

    @Test
    void cancelsInterruptedReplay() {

        try {

            Thread.currentThread().interrupt();

            ReplayResult result = run(sample());

            assertEquals(
                    ReplayStatus.CANCELLED,
                    result.status()
            );

            assertEquals(0, result.processedEvents());

        } finally {

            Thread.interrupted();
        }
    }
}