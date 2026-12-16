package com.marketpulse.sentinel.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AnomalyResponse(

        UUID anomalyId,

        String type,
        String severity,
        String symbol,

        Instant detectedAt,

        String description,

        Map<String, String> metadata

) {

    public AnomalyResponse {

        metadata = Map.copyOf(metadata);
    }
}