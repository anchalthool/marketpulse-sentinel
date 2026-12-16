package com.marketpulse.sentinel.anomaly;

import java.util.List;
import java.util.Objects;

public record DetectionResult(

    String symbol,

    List<MarketAnomaly> anomalies,

    FeedHealth health

) {

    public DetectionResult {

        Objects.requireNonNull(symbol);
        Objects.requireNonNull(anomalies);
        Objects.requireNonNull(health);

        anomalies = List.copyOf(anomalies);
    }

    public boolean hasAnomalies() {

        return !anomalies.isEmpty();
    }

    public boolean isDuplicate() {

        return anomalies.stream()
            .anyMatch(anomaly ->
                anomaly.type()
                    == AnomalyType.DUPLICATE_TRADE
            );
    }

    public boolean hasCriticalAnomaly() {

        return anomalies.stream()
            .anyMatch(anomaly ->
                anomaly.severity()
                    == AnomalySeverity.CRITICAL
            );
    }
}