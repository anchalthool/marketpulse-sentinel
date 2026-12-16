package com.marketpulse.sentinel.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReplayResponse(

        UUID replayId,
        UUID incidentId,

        String symbol,
        String mode,
        String status,

        Instant startedAt,
        Instant completedAt,

        long executionDurationMillis,

        long totalEvents,
        long processedEvents,
        long failedEvents,

        double successRate,
        double eventsPerSecond,

        boolean originalAnomalyReproduced,
        boolean exactMatch,

        String matchLevel,

        List<String> differences,

        AnomalyResponse originalTrigger,

        List<ReplayedAnomalyResponse> detectedAnomalies

) {

    public ReplayResponse {

        differences = List.copyOf(differences);

        detectedAnomalies =
                List.copyOf(detectedAnomalies);
    }
}