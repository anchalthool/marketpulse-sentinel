package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.replay.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentLifecycleIntegrationTest {

    private static final Instant BASE =
            Instant.parse("2026-12-15T15:00:00Z");

    private IncidentRecorder recorder;

    private AnomalyDetectionEngine anomalyEngine;

    private List<MarketIncident> completedIncidents;

    @BeforeEach
    void setUp() {

        recorder = new IncidentRecorder(
                Duration.ofSeconds(60),
                Duration.ofSeconds(60),
                1000,
                2000
        );

        FeedHealthMonitor healthMonitor =
                new FeedHealthMonitor(3, 5);

        anomalyEngine =
                new AnomalyDetectionEngine(
                        healthMonitor
                );

        completedIncidents =
                new ArrayList<>();
    }

    private MarketEvent trade(
            String symbol,
            String tradeId,
            long recordedOffsetSeconds,
            long latencyMillis) {

        Instant receivedTime =
                BASE.plusSeconds(
                        recordedOffsetSeconds
                );

        Instant eventTime =
                receivedTime.minusMillis(
                        latencyMillis
                );

        return new MarketEvent(
                "TEST",
                symbol,
                tradeId,
                new BigDecimal("250.50"),
                new BigDecimal("100"),
                eventTime,
                receivedTime
        );
    }

    private DetectionResult process(
            MarketEvent event) {

        DetectionResult result =
                anomalyEngine.detect(event);

        completedIncidents.addAll(
                recorder.capture(
                        event,
                        result,
                        event.receivedTime()
                )
        );

        return result;
    }

    private void generateIncident() {

        process(trade("AAPL", "T1", 0, 10));

        process(trade("AAPL", "T2", 10, 10));

        process(trade("AAPL", "T3", 20, 2500));

        process(trade("AAPL", "T4", 30, 10));

        process(trade("AAPL", "T5", 40, 10));
    }

    private MarketIncident completeIncident() {

        completedIncidents.addAll(
                recorder.completeExpiredIncidents(
                        BASE.plusSeconds(81)
                )
        );

        assertEquals(
                1,
                completedIncidents.size()
        );

        return completedIncidents.getFirst();
    }

    @Test
    void normalTradesDoNotCreateIncident() {

        process(trade("AAPL", "T1", 0, 10));

        process(trade("AAPL", "T2", 10, 10));

        assertEquals(
                0,
                recorder.activeIncidentCount()
        );

        assertTrue(
                completedIncidents.isEmpty()
        );
    }

    @Test
    void criticalLatencyTriggersIncident() {

        process(trade("AAPL", "T1", 0, 10));

        DetectionResult result = process(
                trade("AAPL", "T2", 10, 2500)
        );

        assertTrue(
                result.hasCriticalAnomaly()
        );

        assertEquals(
                1,
                recorder.activeIncidentCount()
        );

        MarketIncident active = recorder
                .getActiveIncident("AAPL")
                .orElseThrow();

        assertEquals(
                IncidentStatus.RECORDING,
                active.status()
        );

        assertEquals(
                AnomalyType.HIGH_LATENCY,
                active.trigger().type()
        );
    }

    @Test
    void capturesPreAndPostIncidentEvents() {

        generateIncident();

        MarketIncident incident =
                completeIncident();

        assertEquals(
                IncidentStatus.COMPLETED,
                incident.status()
        );

        assertEquals(5, incident.eventCount());

        List<String> tradeIds =
                incident.events()
                        .stream()
                        .map(e -> e.event().tradeId())
                        .toList();

        assertEquals(
                List.of(
                        "T1", "T2", "T3", "T4", "T5"
                ),
                tradeIds
        );
    }

    @Test
    void completesIncidentWithoutAdditionalTrades() {

        generateIncident();

        assertEquals(
                1,
                recorder.activeIncidentCount()
        );

        MarketIncident incident =
                completeIncident();

        assertTrue(incident.isCompleted());

        assertEquals(
                0,
                recorder.activeIncidentCount()
        );
    }

    @Test
    void doesNotCompleteBeforeCaptureWindowEnds() {

        generateIncident();

        List<MarketIncident> expired =
                recorder.completeExpiredIncidents(
                        BASE.plusSeconds(79)
                );

        assertTrue(expired.isEmpty());

        assertEquals(
                1,
                recorder.activeIncidentCount()
        );
    }

    @Test
    void isolatesEventsAcrossStockSymbols() {

        process(trade("AAPL", "A1", 0, 10));

        process(trade("MSFT", "M1", 5, 10));

        process(trade("AAPL", "A2", 20, 2500));

        process(trade("MSFT", "M2", 25, 10));

        process(trade("AAPL", "A3", 30, 10));

        MarketIncident incident =
                completeIncident();

        assertEquals("AAPL", incident.symbol());

        assertEquals(3, incident.eventCount());

        assertTrue(
                incident.events()
                        .stream()
                        .allMatch(e ->
                                e.event().symbol()
                                        .equals("AAPL"))
        );
    }

    @Test
    void preservesEventSequenceOrdering() {

        generateIncident();

        MarketIncident incident =
                completeIncident();

        List<RecordedEvent> events =
                incident.events();

        for (int i = 1; i < events.size(); i++) {

            assertTrue(
                    events.get(i).sequence()
                    > events.get(i - 1).sequence()
            );
        }
    }

    @Test
    void replayReproducesOriginalLatencyAnomaly() {

        generateIncident();

        MarketIncident incident =
                completeIncident();

        HistoricalReplayEngine replayEngine =
                new HistoricalReplayEngine();

        ReplayResult result = replayEngine.replay(
                incident,
                ReplayRequest.instant(
                        incident.incidentId()
                )
        );

        assertEquals(
                ReplayStatus.COMPLETED,
                result.status()
        );

        assertEquals(5, result.processedEvents());

        assertEquals(0, result.failedEvents());

        assertTrue(
                result.originalAnomalyTypeObserved()
        );

        AnomalyComparisonResult comparison =
                new AnomalyComparator()
                        .compare(result);

        assertTrue(comparison.isExactMatch());
    }

    @Test
    void doesNotRecordSameIncidentTwice() {

        generateIncident();

        completeIncident();

        List<MarketIncident> additional =
                recorder.completeExpiredIncidents(
                        BASE.plusSeconds(120)
                );

        assertTrue(additional.isEmpty());
    }

    @Test
    void additionalCriticalAnomalyDoesNotCreateSecondActiveIncident() {

        process(trade("AAPL", "T1", 0, 10));

        process(trade("AAPL", "T2", 20, 2500));

        process(trade("AAPL", "T3", 30, 3000));

        assertEquals(
                1,
                recorder.activeIncidentCount()
        );

        MarketIncident incident =
                completeIncident();

        assertEquals(3, incident.eventCount());

        assertEquals(
                "T2",
                incident.trigger()
                        .metadata()
                        .get("tradeId")
        );
    }
}