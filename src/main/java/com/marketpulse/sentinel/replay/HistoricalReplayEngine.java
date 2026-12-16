package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.DetectionResult;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;
import com.marketpulse.sentinel.incident.IncidentStatus;
import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.RecordedEvent;
import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class HistoricalReplayEngine {

    public ReplayResult replay(
            MarketIncident incident,
            ReplayRequest request) {

        Objects.requireNonNull(incident);
        Objects.requireNonNull(request);

        validateRequest(incident, request);

        UUID replayId = UUID.randomUUID();

        Instant startedAt = Instant.now();

        long startNanos = System.nanoTime();

        ReplayTimeline timeline =
                new ReplayTimeline(incident);

        List<ReplayedAnomaly> detectedAnomalies =
                new ArrayList<>();

        long processedEvents = 0;
        long failedEvents = 0;

        ReplayStatus status = ReplayStatus.COMPLETED;

        Instant historicalStart = timeline.isEmpty()
                ? incident.captureStart()
                : timeline.events()
                        .getFirst()
                        .recordedEvent()
                        .recordedAt();

        ReplayExecutionContext context =
                new ReplayExecutionContext(historicalStart);

        ReplaySpeedController speedController =
                new ReplaySpeedController(request);

        for (ReplayEvent replayEvent : timeline.events()) {

            if (Thread.currentThread().isInterrupted()) {

                status = ReplayStatus.CANCELLED;
                break;
            }

            try {

                // Wait according to the selected replay speed.
                speedController.await(replayEvent);

                RecordedEvent recordedEvent =
                        replayEvent.recordedEvent();

                // Advance historical time.
                context.clock().advanceTo(
                        recordedEvent.recordedAt()
                );

                MarketEvent event = recordedEvent.event();

                DetectionResult detection =
                        context.anomalyEngine().detect(event);

                for (MarketAnomaly anomaly :
                        detection.anomalies()) {

                    detectedAnomalies.add(
                            new ReplayedAnomaly(
                                    recordedEvent.sequence(),
                                    recordedEvent.recordedAt(),
                                    anomaly
                            )
                    );
                }

                if (!detection.isDuplicate()) {

                    context.analyticsEngine().process(event);
                }

                processedEvents++;

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                status = ReplayStatus.CANCELLED;

                System.out.println(
                        "Replay cancelled: " + replayId
                );

                break;

            } catch (RuntimeException e) {

                failedEvents++;

                status = ReplayStatus.FAILED;

                System.err.println(
                        "Replay failed: " + replayId
                                + ", sequence: "
                                + replayEvent.sequence()
                                + ", error: "
                                + e.getMessage()
                );

                break;
            }
        }

        Duration executionDuration =
                Duration.ofNanos(
                        System.nanoTime() - startNanos
                );

        return new ReplayResult(
                replayId,
                incident.incidentId(),
                incident.symbol(),
                request.mode(),
                status,
                startedAt,
                Instant.now(),
                executionDuration,
                timeline.eventCount(),
                processedEvents,
                failedEvents,
                incident.trigger(),
                detectedAnomalies
        );
    }

    private void validateRequest(
            MarketIncident incident,
            ReplayRequest request) {

        if (!incident.incidentId().equals(
                request.incidentId())) {

            throw new IllegalArgumentException(
                    "Incident ID does not match replay request"
            );
        }

        if (incident.status() == IncidentStatus.RECORDING) {

            throw new IllegalArgumentException(
                    "Cannot replay an active incident"
            );
        }
    }
}