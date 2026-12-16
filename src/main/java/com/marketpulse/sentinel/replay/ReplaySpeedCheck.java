package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReplaySpeedCheck {

    public static void main(String[] args) {

        MarketIncident incident = createIncident();

        HistoricalReplayEngine engine =
                new HistoricalReplayEngine();

        ReplayResult instant = engine.replay(
                incident,
                ReplayRequest.instant(incident.incidentId())
        );

        ReplayResult realTime = engine.replay(
                incident,
                ReplayRequest.realTime(incident.incidentId())
        );

        ReplayResult accelerated = engine.replay(
                incident,
                ReplayRequest.accelerated(
                        incident.incidentId(), 2.0)
        );

        System.out.println("\n===== REPLAY BENCHMARK =====");

        printResult(instant);
        printResult(realTime);
        printResult(accelerated);

        verifyConsistency(
                instant,
                realTime,
                accelerated
        );

        double speedup =
                (double) realTime.executionDuration().toNanos()
                / accelerated.executionDuration().toNanos();

        System.out.printf(
                "Observed acceleration: %.2fx%n",
                speedup
        );

        System.out.println(
                "Replay speed verification passed"
        );
    }

    private static MarketIncident createIncident() {

        Instant base =
                Instant.parse("2026-12-15T15:00:00Z");

        MarketEvent first = createTrade(
                "T1", base, 50
        );

        MarketEvent delayed = createTrade(
                "T2", base.plusMillis(500), 2500
        );

        MarketEvent last = createTrade(
                "T3", base.plusMillis(3950), 50
        );

        MarketAnomaly trigger = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                "AAPL",
                base.plusSeconds(3),
                "Synthetic high latency incident",
                Map.of(
                        "tradeId", "T2",
                        "exchange", "TEST",
                        "observedDelayMillis", "2500",
                        "thresholdMillis", "2000"
                )
        );

        return new MarketIncident(
                UUID.randomUUID(),
                "AAPL",
                trigger,
                IncidentStatus.COMPLETED,
                base.minusSeconds(60),
                base.plusSeconds(63),
                List.of(
                        new RecordedEvent(
                                1, first, base
                        ),
                        new RecordedEvent(
                                2, delayed,
                                base.plusSeconds(3)
                        ),
                        new RecordedEvent(
                                3, delayed,
                                base.plusMillis(3100)
                        ),
                        new RecordedEvent(
                                4, last,
                                base.plusSeconds(4)
                        )
                )
        );
    }

    private static MarketEvent createTrade(
            String tradeId,
            Instant eventTime,
            long latencyMillis) {

        return new MarketEvent(
                "TEST",
                "AAPL",
                tradeId,
                new BigDecimal("250.00"),
                new BigDecimal("100"),
                eventTime,
                eventTime.plusMillis(latencyMillis)
        );
    }

    private static void printResult(
            ReplayResult result) {

        System.out.printf(
                "%-12s | Duration: %8d ms"
                        + " | Events: %d"
                        + " | Anomalies: %d"
                        + " | Status: %s%n",

                result.mode(),
                result.executionDuration().toMillis(),
                result.processedEvents(),
                result.anomalyCount(),
                result.status()
        );
    }

    private static List<String> anomalySignatures(
            ReplayResult result) {

        return result.detectedAnomalies()
                .stream()
                .map(a ->
                        a.eventSequence()
                                + ":" + a.anomaly().type()
                                + ":" + a.anomaly().severity()
                )
                .toList();
    }

    private static void verifyConsistency(
            ReplayResult... results) {

        List<String> expected =
                anomalySignatures(results[0]);

        for (ReplayResult result : results) {

            if (result.status() != ReplayStatus.COMPLETED
                    || result.processedEvents() != 4
                    || result.failedEvents() != 0
                    || result.anomalyCount() != 2
                    || !expected.equals(
                            anomalySignatures(result))) {

                throw new IllegalStateException(
                        "Inconsistent replay: "
                                + result.mode()
                );
            }
        }

        System.out.println(
                "All replay modes produced consistent anomalies"
        );
    }
}