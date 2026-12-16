package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HistoricalReplayCheck {

    public static void main(String[] args) {

        Instant base =
                Instant.parse("2026-12-15T15:00:00Z");

        MarketEvent first = createTrade(
                "TRADE-001",
                "250.00",
                base,
                50
        );

        MarketEvent second = createTrade(
                "TRADE-002",
                "250.10",
                base.plusSeconds(1),
                2500
        );

        MarketEvent third = createTrade(
                "TRADE-003",
                "250.20",
                base.plusSeconds(4),
                50
        );

        MarketAnomaly originalTrigger =
                new MarketAnomaly(
                        UUID.randomUUID(),
                        AnomalyType.HIGH_LATENCY,
                        AnomalySeverity.CRITICAL,
                        "AAPL",
                        base.plusMillis(3500),
                        "Synthetic high latency incident",
                        Map.of(
                                "tradeId", "TRADE-002",
                                "observedDelayMillis", "2500"
                        )
                );

        MarketIncident incident =
                new MarketIncident(
                        UUID.randomUUID(),
                        "AAPL",
                        originalTrigger,
                        IncidentStatus.COMPLETED,
                        base.minusSeconds(60),
                        base.plusSeconds(65),
                        List.of(
                                new RecordedEvent(
                                        1,
                                        first,
                                        base.plusMillis(50)
                                ),
                                new RecordedEvent(
                                        2,
                                        second,
                                        base.plusMillis(3500)
                                ),
                                new RecordedEvent(
                                        3,
                                        second,
                                        base.plusMillis(3600)
                                ),
                                new RecordedEvent(
                                        4,
                                        third,
                                        base.plusMillis(4050)
                                )
                        )
                );

        HistoricalReplayEngine engine =
                new HistoricalReplayEngine();

        ReplayRequest request =
                ReplayRequest.instant(
                        incident.incidentId()
                );

        ReplayResult result =
                engine.replay(incident, request);

        AnomalyComparator comparator =
                new AnomalyComparator();

        AnomalyComparisonResult comparison =
                comparator.compare(result);

        // Replay report

        System.out.println(
                "\n========== REPLAY REPORT =========="
        );

        System.out.println(
                "Replay ID: " + result.replayId()
        );

        System.out.println(
                "Symbol: " + result.symbol()
        );

        System.out.println(
                "Status: " + result.status()
        );

        System.out.println(
                "Total events: " + result.totalEvents()
        );

        System.out.println(
                "Processed events: "
                        + result.processedEvents()
        );

        System.out.println(
                "Failed events: " + result.failedEvents()
        );

        System.out.println(
                "Execution duration: "
                        + result.executionDuration().toMillis()
                        + " ms"
        );

        System.out.printf(
                "Throughput: %.2f events/sec%n",
                result.eventsPerSecond()
        );

        System.out.println(
                "Detected anomalies: "
                        + result.anomalyCount()
        );

        for (ReplayedAnomaly anomaly :
                result.detectedAnomalies()) {

            System.out.println(
                    "Sequence: "
                            + anomaly.eventSequence()
                            + " | Type: "
                            + anomaly.anomaly().type()
                            + " | Severity: "
                            + anomaly.anomaly().severity()
            );
        }

        System.out.println(
                "Original anomaly type observed: "
                        + result.originalAnomalyTypeObserved()
        );

        System.out.println(
                "==================================="
        );

        // Anomaly comparison report

        System.out.println(
                "\n========== ANOMALY COMPARISON =========="
        );

        System.out.println(
                "Match level: " + comparison.matchLevel()
        );

        System.out.println(
                "Candidates: " + comparison.candidateCount()
        );

        System.out.println(
                "Original anomaly reproduced: "
                        + comparison.isReproduced()
        );

        comparison.matchedAnomaly().ifPresent(match -> {

            System.out.println(
                    "Matched sequence: "
                            + match.eventSequence()
            );
        });

        for (String difference :
                comparison.differences()) {

            System.out.println(
                    "Difference: " + difference
            );
        }

        System.out.println(
                "========================================"
        );

        // Verification

        if (result.status() != ReplayStatus.COMPLETED
                || result.processedEvents() != 4
                || result.failedEvents() != 0
                || result.anomalyCount() != 2
                || !result.originalAnomalyTypeObserved()
                || !comparison.isReproduced()
                || comparison.matchLevel()
                        != AnomalyMatchLevel.PARTIAL_MATCH
                || comparison.candidateCount() != 1
                || comparison.matchedAnomaly()
                        .orElseThrow()
                        .eventSequence() != 2) {

            throw new IllegalStateException(
                    "Replay verification failed"
            );
        }

        System.out.println(
                "Replay verification passed"
        );
    }

    private static MarketEvent createTrade(
            String tradeId,
            String price,
            Instant eventTime,
            long latencyMillis) {

        return new MarketEvent(
                "TEST",
                "AAPL",
                tradeId,
                new BigDecimal(price),
                new BigDecimal("100"),
                eventTime,
                eventTime.plusMillis(latencyMillis)
        );
    }
}