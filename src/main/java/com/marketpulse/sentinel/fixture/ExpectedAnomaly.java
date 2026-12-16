package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;

import java.util.Map;
import java.util.Objects;

public record ExpectedAnomaly(

        long eventSequence,

        AnomalyType type,

        AnomalySeverity severity,

        String symbol,

        Map<String, String> metadata

) {

    public ExpectedAnomaly {

        if (eventSequence < 0) {

            throw new IllegalArgumentException(
                    "Event sequence cannot be negative"
            );
        }

        Objects.requireNonNull(type);
        Objects.requireNonNull(severity);
        Objects.requireNonNull(symbol);

        metadata = Map.copyOf(metadata);
    }
}