package com.marketpulse.sentinel.incident;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.DetectionResult;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

public class IncidentRecorder {

    private final Duration preCapture;

    private final Duration postCapture;

    private final int bufferCapacity;

    private final int incidentCapacity;

    private final Map<String, RollingEventBuffer> buffers =
        new HashMap<>();

    private final Map<String, ActiveIncident> activeIncidents =
        new HashMap<>();

    private final Map<String, Instant> latestTimes =
        new HashMap<>();

    private long sequence = 0;

    private static class ActiveIncident {

        private final UUID incidentId =
            UUID.randomUUID();

        private final MarketAnomaly trigger;

        private final Instant captureStart;

        private final Instant captureEnd;

        private final List<RecordedEvent> events;

        private boolean truncated;

        ActiveIncident(
                MarketAnomaly trigger,
                Instant captureStart,
                Instant captureEnd,
                List<RecordedEvent> history) {

            this.trigger = trigger;

            this.captureStart = captureStart;

            this.captureEnd = captureEnd;

            this.events = new ArrayList<>(history);
        }

        MarketIncident snapshot(IncidentStatus status) {

            return new MarketIncident(
                incidentId,
                trigger.symbol(),
                trigger,
                status,
                captureStart,
                captureEnd,
                events
            );
        }
    }

    public IncidentRecorder(
            Duration preCapture,
            Duration postCapture,
            int bufferCapacity,
            int incidentCapacity) {

        Objects.requireNonNull(preCapture);
        Objects.requireNonNull(postCapture);

        if (preCapture.isZero()
                || preCapture.isNegative()
                || postCapture.isZero()
                || postCapture.isNegative()) {

            throw new IllegalArgumentException(
                "Capture durations must be positive"
            );
        }

        if (bufferCapacity <= 0
                || incidentCapacity < bufferCapacity) {

            throw new IllegalArgumentException(
                "Invalid recording capacity"
            );
        }

        this.preCapture = preCapture;
        this.postCapture = postCapture;
        this.bufferCapacity = bufferCapacity;
        this.incidentCapacity = incidentCapacity;
    }

    private Instant recordingTime(
            String symbol,
            Instant now) {

        Instant previous = latestTimes.get(symbol);

        if (previous != null && now.isBefore(previous)) {

            return previous;
        }

        latestTimes.put(symbol, now);

        return now;
    }

    public synchronized Optional<MarketIncident> recordEvent(
        MarketEvent event,
        Instant now) {

        String symbol = event.symbol();

        now = recordingTime(symbol, now);

        Optional<MarketIncident> completed =
            Optional.empty();

        ActiveIncident active =
            activeIncidents.get(symbol);

        if (active != null
                && now.isAfter(active.captureEnd)) {

            completed = Optional.of(
                finishIncident(symbol)
            );

            active = null;
        }

        RecordedEvent recorded = new RecordedEvent(
            sequence++,
            event,
            now
        );

        RollingEventBuffer buffer =
            buffers.computeIfAbsent(
                symbol,
                key -> new RollingEventBuffer(
                    preCapture,
                    bufferCapacity
                )
            );

        buffer.add(recorded);

        if (active != null) {

            if (active.events.size() < incidentCapacity) {

                active.events.add(recorded);

            } else {

                active.truncated = true;
            }
        }

        return completed;
    }

    public synchronized Optional<MarketIncident> triggerIncident(
        MarketAnomaly anomaly,
        Instant now){

        if (anomaly.severity()
                != AnomalySeverity.CRITICAL) {

            return Optional.empty();
        }

        String symbol = anomaly.symbol();

        if (activeIncidents.containsKey(symbol)) {

            return Optional.empty();
        }

        now = recordingTime(symbol, now);

        RollingEventBuffer buffer =
            buffers.computeIfAbsent(
                symbol,
                key -> new RollingEventBuffer(
                    preCapture,
                    bufferCapacity
                )
            );

        List<RecordedEvent> history =
            buffer.snapshot(now);

        ActiveIncident incident = new ActiveIncident(
            anomaly,
            now.minus(preCapture),
            now.plus(postCapture),
            history
        );

        activeIncidents.put(symbol, incident);

        return Optional.of(
            incident.snapshot(IncidentStatus.RECORDING)
        );
    }

    private MarketIncident finishIncident(String symbol) {

        ActiveIncident incident =
            activeIncidents.remove(symbol);

        IncidentStatus status = incident.truncated
            ? IncidentStatus.FAILED
            : IncidentStatus.COMPLETED;

        return incident.snapshot(status);
    }

    public synchronized Optional<MarketIncident> getActiveIncident(
        String symbol) {

        ActiveIncident incident =
            activeIncidents.get(symbol);

        if (incident == null) {

            return Optional.empty();
        }

        return Optional.of(
            incident.snapshot(IncidentStatus.RECORDING)
        );
    }

    public synchronized List<MarketIncident> capture(
        MarketEvent event,
        DetectionResult result,
        Instant now) {

    Objects.requireNonNull(event);
    Objects.requireNonNull(result);
    Objects.requireNonNull(now);

    if (!event.symbol().equals(result.symbol())) {

        throw new IllegalArgumentException(
            "Event and detection result symbols must match"
        );
    }

    List<MarketIncident> completed =
        new ArrayList<>();

    recordEvent(event, now)
        .ifPresent(completed::add);

    for (MarketAnomaly anomaly : result.anomalies()) {

        triggerIncident(anomaly, now);
    }

    return List.copyOf(completed);
}

    public List<MarketIncident> completeExpiredIncidents(
        Instant now) {

    Objects.requireNonNull(now);

    List<MarketIncident> completed =
        new ArrayList<>();

    List<String> expiredSymbols =
        new ArrayList<>();

    for (var entry : activeIncidents.entrySet()) {

        ActiveIncident incident = entry.getValue();

        if (now.isAfter(incident.captureEnd)) {

            expiredSymbols.add(entry.getKey());
        }
    }

    for (String symbol : expiredSymbols) {

        completed.add(
            finishIncident(symbol)
        );
    }

    return List.copyOf(completed);
}

    public synchronized int activeIncidentCount() {

        return activeIncidents.size();
    }
}