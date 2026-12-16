package com.marketpulse.sentinel.api.dto;

import java.time.Instant;
import java.util.UUID;

public record IncidentSummaryResponse(

        UUID incidentId,

        String symbol,
        String triggerType,
        String severity,
        String status,

        Instant captureStart,
        Instant captureEnd,

        int eventCount

) {}