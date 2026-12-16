package com.marketpulse.sentinel.api.dto;

import java.util.Map;

public record AnomalySummaryResponse(

        long totalAnomalies,
        long criticalAnomalies,

        Map<String, Long> countsByType

) {

    public AnomalySummaryResponse {

        countsByType = Map.copyOf(countsByType);
    }
}