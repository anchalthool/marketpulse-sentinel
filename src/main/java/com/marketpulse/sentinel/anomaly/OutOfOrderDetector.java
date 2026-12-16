package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class OutOfOrderDetector implements AnomalyDetector {

    private final Duration allowedLateness;

    private final Map<String, Instant> latestEventTimes =
        new HashMap<>();

    public OutOfOrderDetector(Duration allowedLateness) {

        if (allowedLateness.isNegative()) {

            throw new IllegalArgumentException(
                "Allowed lateness cannot be negative"
            );
        }

        this.allowedLateness = allowedLateness;
    }
    @Override
    public Optional<MarketAnomaly> detect(
            MarketEvent event) {

        Instant currentTime = event.eventTime();

        Instant latestTime =
            latestEventTimes.get(event.symbol());

        if (latestTime == null
                || currentTime.isAfter(latestTime)) {

            latestEventTimes.put(
                event.symbol(),
                currentTime
            );

            return Optional.empty();
        }

        Duration lateness = Duration.between(
            currentTime,
            latestTime
        );

        if (lateness.compareTo(allowedLateness) > 0) {

            return Optional.of(new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.OUT_OF_ORDER_EVENT,
                AnomalySeverity.WARNING,
                event.symbol(),
                Instant.now(),
                "Late market event detected",
                Map.of(
                    "tradeId", event.tradeId(),
                    "eventTime",
                        currentTime.toString(),
                    "latestEventTime",
                        latestTime.toString(),
                    "latenessMillis",
                        String.valueOf(lateness.toMillis()),
                    "allowedLatenessMillis",
                        String.valueOf(
                            allowedLateness.toMillis()
                        )
                )
            ));
        }

        return Optional.empty();
    }
}