package com.marketpulse.sentinel.incident;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Instant;
import java.util.Objects;

public record RecordedEvent(

    long sequence,

    MarketEvent event,

    Instant recordedAt

) {

    public RecordedEvent {

        Objects.requireNonNull(event);

        Objects.requireNonNull(recordedAt);

        if (sequence < 0) {

            throw new IllegalArgumentException(
                "Sequence cannot be negative"
            );
        }
    }
}