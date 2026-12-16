package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.RecordedEvent;

import java.time.Duration;
import java.util.Objects;

public record ReplayEvent(

    RecordedEvent recordedEvent,

    Duration offsetFromStart,

    Duration delayFromPrevious

) {

    public ReplayEvent {

        Objects.requireNonNull(recordedEvent);

        Objects.requireNonNull(offsetFromStart);

        Objects.requireNonNull(delayFromPrevious);

        if (offsetFromStart.isNegative()
                || delayFromPrevious.isNegative()) {

            throw new IllegalArgumentException(
                "Replay timing cannot be negative"
            );
        }

        if (delayFromPrevious.compareTo(
                offsetFromStart) > 0) {

            throw new IllegalArgumentException(
                "Delay cannot exceed total offset"
            );
        }
    }

    public long sequence() {

        return recordedEvent.sequence();
    }
}