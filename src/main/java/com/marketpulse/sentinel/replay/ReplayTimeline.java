package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.RecordedEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class ReplayTimeline {

    private final List<ReplayEvent> events;

    private final Duration originalDuration;

    public ReplayTimeline(MarketIncident incident) {

        Objects.requireNonNull(incident);

        List<RecordedEvent> orderedEvents =
            new ArrayList<>(incident.events());

        orderedEvents.sort(
            Comparator.comparingLong(
                RecordedEvent::sequence
            )
        );

        validateEvents(
            orderedEvents,
            incident.symbol()
        );

        this.events =
            buildTimeline(orderedEvents);

        this.originalDuration =
            events.isEmpty()
                ? Duration.ZERO
                : events.getLast().offsetFromStart();
    }

    private void validateEvents(
            List<RecordedEvent> events,
            String symbol) {

        RecordedEvent previous = null;

        for (RecordedEvent current : events) {

            if (!current.event().symbol().equals(symbol)) {

                throw new IllegalArgumentException(
                    "Unexpected symbol in incident: "
                    + current.event().symbol()
                );
            }

            if (previous != null) {

                if (current.sequence()
                        <= previous.sequence()) {

                    throw new IllegalArgumentException(
                        "Duplicate or invalid sequence: "
                        + current.sequence()
                    );
                }

                if (current.recordedAt().isBefore(
                        previous.recordedAt())) {

                    throw new IllegalArgumentException(
                        "Recording timestamp moved backward"
                        + " at sequence: "
                        + current.sequence()
                    );
                }
            }

            previous = current;
        }
    }

    private List<ReplayEvent> buildTimeline(
            List<RecordedEvent> orderedEvents) {

        if (orderedEvents.isEmpty()) {

            return List.of();
        }

        List<ReplayEvent> timeline =
            new ArrayList<>(orderedEvents.size());

        Instant firstTime =
            orderedEvents.getFirst().recordedAt();

        Instant previousTime = firstTime;

        for (RecordedEvent event : orderedEvents) {

            Instant currentTime =
                event.recordedAt();

            Duration offset = Duration.between(
                firstTime,
                currentTime
            );

            Duration delay = Duration.between(
                previousTime,
                currentTime
            );

            timeline.add(
                new ReplayEvent(
                    event,
                    offset,
                    delay
                )
            );

            previousTime = currentTime;
        }

        return List.copyOf(timeline);
    }

    public List<ReplayEvent> events() {

        return events;
    }

    public Duration originalDuration() {

        return originalDuration;
    }

    public int eventCount() {

        return events.size();
    }

    public boolean isEmpty() {

        return events.isEmpty();
    }
}