package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;

import java.time.*;
import java.math.BigDecimal;
import java.util.*;

final class ReplayTestFixtures {

    static final Instant BASE =
            Instant.parse("2026-12-15T15:00:00Z");

    static MarketEvent trade(
            String id, long offset, long delay) {

        Instant time = BASE.plusMillis(offset);

        return new MarketEvent(
                "TEST", "AAPL", id,
                new BigDecimal("250"),
                new BigDecimal("100"),
                time,
                time.plusMillis(delay)
        );
    }

    static RecordedEvent recorded(long seq, long offset) {

        return new RecordedEvent(
                seq,
                trade("T" + seq, offset, 0),
                BASE.plusMillis(offset)
        );
    }

    static MarketAnomaly anomaly(
            AnomalyType type,
            AnomalySeverity severity,
            Map<String, String> metadata) {

        return new MarketAnomaly(
                UUID.randomUUID(),
                type,
                severity,
                "AAPL",
                BASE,
                "test",
                metadata
        );
    }

    static MarketAnomaly trigger() {

        return anomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                Map.of(
                        "tradeId", "T2",
                        "exchange", "TEST",
                        "observedDelayMillis", "2500",
                        "thresholdMillis", "2000"
                )
        );
    }

    static MarketIncident incident(
            List<RecordedEvent> events,
            IncidentStatus status) {

        return new MarketIncident(
                UUID.randomUUID(),
                "AAPL",
                trigger(),
                status,
                BASE.minusSeconds(60),
                BASE.plusSeconds(600),
                events
        );
    }

    static MarketIncident sample() {

        MarketEvent delayed = trade("T2", 1000, 2500);

        return incident(
                List.of(
                        recorded(1, 0),
                        new RecordedEvent(
                                2, delayed, BASE.plusMillis(3500)),
                        new RecordedEvent(
                                3, delayed, BASE.plusMillis(3600)),
                        recorded(4, 4000)
                ),
                IncidentStatus.COMPLETED
        );
    }

    static ReplayResult result(
            MarketAnomaly original,
            ReplayedAnomaly... anomalies) {

        return new ReplayResult(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "AAPL",
                ReplayMode.INSTANT,
                ReplayStatus.COMPLETED,
                BASE,
                BASE.plusSeconds(1),
                Duration.ofSeconds(1),
                10, 10, 0,
                original,
                List.of(anomalies)
        );
    }

    static ReplayedAnomaly replayed(
            long seq, MarketAnomaly anomaly) {

        return new ReplayedAnomaly(
                seq,
                BASE.plusMillis(seq),
                anomaly
        );
    }
}