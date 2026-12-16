package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class LatencyDetector implements AnomalyDetector  {

    private final long warningThreshold;
    private final long criticalThreshold;
    private final long clockSkewTolerance;

    public LatencyDetector(
            long warningThreshold,
            long criticalThreshold,
            long clockSkewTolerance) {

        if (warningThreshold <= 0
                || criticalThreshold <= warningThreshold
                || clockSkewTolerance < 0) {

            throw new IllegalArgumentException(
                "Invalid latency thresholds"
            );
        }

        this.warningThreshold = warningThreshold;
        this.criticalThreshold = criticalThreshold;
        this.clockSkewTolerance = clockSkewTolerance;
    }

    public Optional<MarketAnomaly> detect(
            MarketEvent event) {

        long delay = event.observedDelayMillis();

        if (delay < -clockSkewTolerance) {

            return Optional.of(createAnomaly(
                event,
                AnomalyType.CLOCK_SKEW,
                AnomalySeverity.WARNING,
                delay,
                clockSkewTolerance
            ));
        }

        if (delay >= criticalThreshold) {

            return Optional.of(createAnomaly(
                event,
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                delay,
                criticalThreshold
            ));
        }

        if (delay >= warningThreshold) {

            return Optional.of(createAnomaly(
                event,
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING,
                delay,
                warningThreshold
            ));
        }

        return Optional.empty();
    }

    private MarketAnomaly createAnomaly(
            MarketEvent event,
            AnomalyType type,
            AnomalySeverity severity,
            long delay,
            long threshold) {

        return new MarketAnomaly(
            UUID.randomUUID(),
            type,
            severity,
            event.symbol(),
            Instant.now(),
            "Abnormal observed market data delay",
            Map.of(
                "tradeId", event.tradeId(),
                "observedDelayMillis",
                    String.valueOf(delay),
                "thresholdMillis",
                    String.valueOf(threshold),
                "exchange", event.exchange()
            )
        );
    }
}