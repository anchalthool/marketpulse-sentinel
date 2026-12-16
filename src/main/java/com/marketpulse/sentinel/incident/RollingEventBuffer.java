package com.marketpulse.sentinel.incident;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

public class RollingEventBuffer {

    private final Duration retention;

    private final int maxCapacity;

    private final Deque<RecordedEvent> events =
        new ArrayDeque<>();

    private long capacityEvictions;

    private Instant latestTime;

    public RollingEventBuffer(
            Duration retention,
            int maxCapacity) {

        Objects.requireNonNull(retention);

        if (retention.isZero()
                || retention.isNegative()) {

            throw new IllegalArgumentException(
                "Retention must be positive"
            );
        }

        if (maxCapacity <= 0) {

            throw new IllegalArgumentException(
                "Capacity must be positive"
            );
        }

        this.retention = retention;

        this.maxCapacity = maxCapacity;
    }

    public void add(RecordedEvent event) {

        Objects.requireNonNull(event);

        Instant now = event.recordedAt();

        advanceTime(now);

        if (events.size() >= maxCapacity) {

            events.removeFirst();

            capacityEvictions++;
        }

        events.addLast(event);
    }

    private void advanceTime(Instant now) {

        Objects.requireNonNull(now);

        if (latestTime != null
                && now.isBefore(latestTime)) {

            throw new IllegalArgumentException(
                "Recording time cannot move backwards"
            );
        }

        latestTime = now;

        removeExpiredEvents(now);
    }

    private void removeExpiredEvents(Instant now) {

        Instant cutoff = now.minus(retention);

        while (!events.isEmpty()
                && events.peekFirst()
                    .recordedAt()
                    .isBefore(cutoff)) {

            events.removeFirst();
        }
    }

    public List<RecordedEvent> snapshot(Instant now) {

        advanceTime(now);

        return List.copyOf(events);
    }

    public int size() {

        return events.size();
    }

    public long getCapacityEvictions() {

        return capacityEvictions;
    }

    public void clear() {

        events.clear();

        latestTime = null;

        capacityEvictions = 0;
    }
}