package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.replay.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class FixtureTestData {

    static final Instant BASE =
            Instant.parse("2026-12-15T15:00:00Z");

    private FixtureTestData() {
    }

    static MarketEvent trade(
            String tradeId,
            long offsetMillis,
            long delayMillis) {

        Instant eventTime =
                BASE.plusMillis(offsetMillis);

        return new MarketEvent(
                "TEST",
                "AAPL",
                tradeId,
                new BigDecimal("250.123456789"),
                new BigDecimal("100.25"),
                eventTime,
                eventTime.plusMillis(delayMillis)
        );
    }

    static MarketAnomaly trigger() {

        return new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                "AAPL",
                BASE.plusMillis(3500),
                "Critical market data latency",
                Map.of(
                        "tradeId", "T2",
                        "exchange", "TEST",
                        "observedDelayMillis", "2500",
                        "thresholdMillis", "2000"
                )
        );
    }

    static MarketIncident incident(
            IncidentStatus status) {

        MarketEvent normal =
                trade("T1", 0, 0);

        MarketEvent delayed =
                trade("T2", 1000, 2500);

        MarketEvent recovery =
                trade("T3", 4000, 0);

        List<RecordedEvent> events = List.of(

                new RecordedEvent(
                        1, normal, BASE
                ),

                new RecordedEvent(
                        2, delayed,
                        BASE.plusMillis(3500)
                ),

                new RecordedEvent(
                        3, delayed,
                        BASE.plusMillis(3600)
                ),

                new RecordedEvent(
                        4, recovery,
                        BASE.plusMillis(4000)
                )
        );

        return new MarketIncident(
                UUID.randomUUID(),
                "AAPL",
                trigger(),
                status,
                BASE.minusSeconds(60),
                BASE.plusSeconds(60),
                events
        );
    }

    static MarketIncident completedIncident() {

        return incident(IncidentStatus.COMPLETED);
    }

    static ExpectedAnomaly expectedLatency() {

        return new ExpectedAnomaly(
                2,
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                "AAPL",
                trigger().metadata()
        );
    }

    static RegressionFixture fixture() {

        MarketIncident incident =
                completedIncident();

        ReplayResult replay =
                new HistoricalReplayEngine().replay(
                        incident,
                        ReplayRequest.instant(
                                incident.incidentId())
                );

        List<ExpectedAnomaly> expectations =
                replay.detectedAnomalies()
                        .stream()
                        .map(a -> new ExpectedAnomaly(
                                a.eventSequence(),
                                a.anomaly().type(),
                                a.anomaly().severity(),
                                a.anomaly().symbol(),
                                a.anomaly().metadata()
                        ))
                        .toList();

        return new RegressionFixture(
                1,
                UUID.randomUUID(),
                "AAPL-regression-test",
                BASE,
                incident,
                expectations
        );
    }

    static RegressionFixture withExpectations(
            RegressionFixture fixture,
            List<ExpectedAnomaly> expectations) {

        return new RegressionFixture(
                fixture.schemaVersion(),
                fixture.fixtureId(),
                fixture.name(),
                fixture.exportedAt(),
                fixture.incident(),
                expectations
        );
    }

    static ReplayResult execution(
            ReplayStatus status,
            long total,
            long processed,
            long failed) {

        return new ReplayResult(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "AAPL",
                ReplayMode.INSTANT,
                status,
                BASE,
                BASE.plusSeconds(1),
                Duration.ofSeconds(1),
                total,
                processed,
                failed,
                trigger(),
                List.of()
        );
    }

    static RegressionFixture singleTrade(ExpectedAnomaly... expected) {
        var event = completedIncident().events().get(1);
        var incident = new MarketIncident(UUID.randomUUID(), "AAPL", trigger(),
                IncidentStatus.COMPLETED, BASE, BASE.plusSeconds(60), List.of(event));
        return new RegressionFixture(1, UUID.randomUUID(), "Latency – AAPL", BASE.plusSeconds(90),
                incident, List.of(expected));
    }
}
