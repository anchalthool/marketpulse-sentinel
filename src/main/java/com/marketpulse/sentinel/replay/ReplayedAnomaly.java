package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import java.time.Instant;
import java.util.Objects;

public record ReplayedAnomaly(

    long eventSequence,

    Instant originalRecordedAt,

    MarketAnomaly anomaly

) {

    public ReplayedAnomaly {

        if (eventSequence < 0) {

            throw new IllegalArgumentException(
                "Event sequence cannot be negative"
            );
        }

        Objects.requireNonNull(originalRecordedAt);

        Objects.requireNonNull(anomaly);
    }
}