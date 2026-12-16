package com.marketpulse.sentinel.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IncidentDetailResponse(

        UUID incidentId,

        String symbol,
        String status,

        AnomalyResponse trigger,

        Instant captureStart,
        Instant captureEnd,

        int eventCount,

        List<RecordedEventResponse> events

) {

    public IncidentDetailResponse {

        events = List.copyOf(events);
    }
}