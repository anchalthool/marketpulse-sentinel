package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record ReplayResult(

    UUID replayId,

    UUID incidentId,

    String symbol,

    ReplayMode mode,

    ReplayStatus status,

    Instant startedAt,

    Instant completedAt,

    Duration executionDuration,

    long totalEvents,

    long processedEvents,

    long failedEvents,

    MarketAnomaly originalTrigger,

    List<ReplayedAnomaly> detectedAnomalies

) {

    public ReplayResult {

        Objects.requireNonNull(replayId);
        Objects.requireNonNull(incidentId);
        Objects.requireNonNull(symbol);
        Objects.requireNonNull(mode);
        Objects.requireNonNull(status);
        Objects.requireNonNull(startedAt);
        Objects.requireNonNull(completedAt);
        Objects.requireNonNull(executionDuration);
        Objects.requireNonNull(originalTrigger);

        detectedAnomalies =
            List.copyOf(detectedAnomalies);

        if (executionDuration.isNegative()) {

            throw new IllegalArgumentException(
                "Execution duration cannot be negative"
            );
        }

        if (totalEvents < 0
                || processedEvents < 0
                || failedEvents < 0) {

            throw new IllegalArgumentException(
                "Event counts cannot be negative"
            );
        }

        if (processedEvents > totalEvents
                || failedEvents >
                    totalEvents - processedEvents) {

            throw new IllegalArgumentException(
                "Invalid event counts"
            );
        }

        if (status != ReplayStatus.COMPLETED
                && status != ReplayStatus.FAILED
                && status != ReplayStatus.CANCELLED) {

            throw new IllegalArgumentException(
                "Replay result requires a terminal status"
            );
        }
    }

    public int anomalyCount() {

        return detectedAnomalies.size();
    }

    public double successRate() {

        if (totalEvents == 0) {

            return 0.0;
        }

        return (double) processedEvents
            / totalEvents * 100;
    }

    public double eventsPerSecond() {

        double seconds =
            executionDuration.toNanos()
                / 1_000_000_000.0;

        if (seconds <= 0) {

            return 0.0;
        }

        return processedEvents / seconds;
    }

    public boolean originalAnomalyTypeObserved() {

        return detectedAnomalies.stream()
            .anyMatch(replayed ->
                replayed.anomaly().type()
                    == originalTrigger.type()

                && replayed.anomaly().symbol()
                    .equals(originalTrigger.symbol())
            );
    }
}