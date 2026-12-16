package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ReplayTimelineCheck {

    public static void main(String[] args) {

        Instant base =
            Instant.parse("2026-12-15T15:00:00Z");

        MarketEvent trade = new MarketEvent(
            "TEST",
            "AAPL",
            "TRADE-001",
            new BigDecimal("250.50"),
            new BigDecimal("100"),
            base,
            base.plusMillis(50)
        );

        MarketAnomaly anomaly = new MarketAnomaly(
            UUID.randomUUID(),
            AnomalyType.HIGH_LATENCY,
            AnomalySeverity.CRITICAL,
            "AAPL",
            base,
            "Synthetic timeline test",
            Map.of()
        );

        MarketIncident incident = new MarketIncident(
            UUID.randomUUID(),
            "AAPL",
            anomaly,
            IncidentStatus.COMPLETED,
            base.minusSeconds(60),
            base.plusSeconds(60),
            List.of(
                new RecordedEvent(
                    106,
                    trade,
                    base.plusMillis(400)
                ),
                new RecordedEvent(
                    101,
                    trade,
                    base
                ),
                new RecordedEvent(
                    104,
                    trade,
                    base.plusMillis(200)
                )
            )
        );

        ReplayTimeline timeline =
            new ReplayTimeline(incident);

        System.out.println(
            "\n========== REPLAY TIMELINE =========="
        );

        for (ReplayEvent event : timeline.events()) {

            System.out.println(
                "Sequence: " + event.sequence()

                + " | Offset: "
                + event.offsetFromStart().toMillis()
                + " ms"

                + " | Delay: "
                + event.delayFromPrevious().toMillis()
                + " ms"
            );
        }

        System.out.println(
            "Total events: "
            + timeline.eventCount()
        );

        System.out.println(
            "Original duration: "
            + timeline.originalDuration().toMillis()
            + " ms"
        );

        System.out.println(
            "====================================="
        );
    }
}