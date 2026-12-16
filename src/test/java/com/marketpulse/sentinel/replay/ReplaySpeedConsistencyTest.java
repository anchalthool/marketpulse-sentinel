package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class ReplaySpeedConsistencyTest {

    private final HistoricalReplayEngine engine =
            new HistoricalReplayEngine();

    private List<String> signatures(ReplayResult result) {

        return result.detectedAnomalies()
                .stream()
                .map(a ->
                        a.eventSequence()
                        + ":" + a.anomaly().type()
                        + ":" + a.anomaly().severity()
                )
                .toList();
    }

    @Test
    void preservesAnomaliesAcrossSpeeds() {

        MarketIncident incident = sample();

        ReplayResult instant = engine.replay(
                incident,
                ReplayRequest.instant(
                        incident.incidentId())
        );

        ReplayResult accelerated = engine.replay(
                incident,
                ReplayRequest.accelerated(
                        incident.incidentId(), 1000)
        );

        assertEquals(
                ReplayStatus.COMPLETED,
                instant.status()
        );

        assertEquals(
                ReplayStatus.COMPLETED,
                accelerated.status()
        );

        assertEquals(
                signatures(instant),
                signatures(accelerated)
        );

        assertEquals(2, instant.anomalyCount());

        assertEquals(2, accelerated.anomalyCount());
    }

    @Test
    void duplicateExpiresUsingHistoricalTime() {

        MarketEvent event = trade("T1", 0, 0);

        MarketIncident incident = incident(
                List.of(
                        new RecordedEvent(
                                1, event, BASE
                        ),
                        new RecordedEvent(
                                2, event,
                                BASE.plusSeconds(360)
                        )
                ),
                IncidentStatus.COMPLETED
        );

        ReplayResult result = engine.replay(
                incident,
                ReplayRequest.instant(
                        incident.incidentId())
        );

        assertEquals(
                ReplayStatus.COMPLETED,
                result.status()
        );

        assertEquals(2, result.processedEvents());

        assertFalse(
                result.detectedAnomalies()
                        .stream()
                        .anyMatch(a ->
                                a.anomaly().type()
                                == AnomalyType.DUPLICATE_TRADE)
        );
    }

    @Test
    void duplicateDetectedWithinHistoricalTtl() {

        MarketEvent event = trade("T1", 0, 0);

        MarketIncident incident = incident(
                List.of(
                        new RecordedEvent(
                                1, event, BASE
                        ),
                        new RecordedEvent(
                                2, event,
                                BASE.plusSeconds(240)
                        )
                ),
                IncidentStatus.COMPLETED
        );

        ReplayResult result = engine.replay(
                incident,
                ReplayRequest.instant(
                        incident.incidentId())
        );

        assertEquals(
                ReplayStatus.COMPLETED,
                result.status()
        );

        assertTrue(
                result.detectedAnomalies()
                        .stream()
                        .anyMatch(a ->
                                a.eventSequence() == 2
                                && a.anomaly().type()
                                == AnomalyType.DUPLICATE_TRADE)
        );
    }
}