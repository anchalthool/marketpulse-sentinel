package com.marketpulse.sentinel.api.mapper;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.RecordedEvent;

import com.marketpulse.sentinel.api.dto.IncidentSummaryResponse;
import com.marketpulse.sentinel.api.dto.IncidentDetailResponse;
import com.marketpulse.sentinel.api.dto.RecordedEventResponse;

import java.util.List;

public final class IncidentMapper {

    private IncidentMapper() {}

    public static IncidentSummaryResponse toSummary(
            MarketIncident incident
    ) {

        return new IncidentSummaryResponse(
                incident.incidentId(),
                incident.symbol(),
                incident.trigger().type().name(),
                incident.trigger().severity().name(),
                incident.status().name(),
                incident.captureStart(),
                incident.captureEnd(),
                incident.eventCount()
        );
    }

    public static RecordedEventResponse toRecordedEvent(
            RecordedEvent recordedEvent
    ) {

        return new RecordedEventResponse(
                recordedEvent.sequence(),
                recordedEvent.recordedAt(),
                TradeMapper.toResponse(
                        recordedEvent.event()
                )
        );
    }

    public static IncidentDetailResponse toDetail(
            MarketIncident incident
    ) {

        List<RecordedEventResponse> events =
                incident.events()
                        .stream()
                        .map(IncidentMapper::toRecordedEvent)
                        .toList();

        return new IncidentDetailResponse(
                incident.incidentId(),
                incident.symbol(),
                incident.status().name(),
                AnomalyMapper.toResponse(
                        incident.trigger()
                ),
                incident.captureStart(),
                incident.captureEnd(),
                incident.eventCount(),
                events
        );
    }
}