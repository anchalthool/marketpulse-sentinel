package com.marketpulse.sentinel.incident;

import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record MarketIncident(

    UUID incidentId,

    String symbol,

    MarketAnomaly trigger,

    IncidentStatus status,

    Instant captureStart,

    Instant captureEnd,

    List<RecordedEvent> events

) {

    public MarketIncident {

        Objects.requireNonNull(incidentId);

        Objects.requireNonNull(symbol);

        Objects.requireNonNull(trigger);

        Objects.requireNonNull(status);

        Objects.requireNonNull(captureStart);

        Objects.requireNonNull(captureEnd);

        Objects.requireNonNull(events);

        if (captureEnd.isBefore(captureStart)) {

            throw new IllegalArgumentException(
                "Invalid capture window"
            );
        }

        if (!symbol.equals(trigger.symbol())) {

            throw new IllegalArgumentException(
                "Incident and trigger symbols must match"
            );
        }

        events = List.copyOf(events);
    }

    public int eventCount() {

        return events.size();
    }

    public boolean isCompleted() {

        return status == IncidentStatus.COMPLETED;
    }
}