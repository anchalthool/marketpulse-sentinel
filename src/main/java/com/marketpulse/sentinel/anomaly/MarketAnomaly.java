package com.marketpulse.sentinel.anomaly;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record MarketAnomaly(

        UUID anomalyId,

        AnomalyType type,

        AnomalySeverity severity,

        String symbol,

        Instant detectedAt,

        String description,

        Map<String, String> metadata

) {

    public MarketAnomaly {

        Objects.requireNonNull(anomalyId);
        Objects.requireNonNull(type);
        Objects.requireNonNull(severity);
        Objects.requireNonNull(symbol);
        Objects.requireNonNull(detectedAt);
        Objects.requireNonNull(description);
        Objects.requireNonNull(metadata);

        metadata = Map.copyOf(metadata);
    }
}