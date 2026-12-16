package com.marketpulse.sentinel.api.mapper;

import com.marketpulse.sentinel.replay.ReplayReport;
import com.marketpulse.sentinel.replay.ReplayResult;
import com.marketpulse.sentinel.replay.ReplayedAnomaly;
import com.marketpulse.sentinel.replay.AnomalyComparisonResult;

import com.marketpulse.sentinel.api.dto.ReplayResponse;
import com.marketpulse.sentinel.api.dto.ReplayedAnomalyResponse;

import java.util.List;

public final class ReplayMapper {

    private ReplayMapper() {}

    public static ReplayedAnomalyResponse toAnomalyResponse(
            ReplayedAnomaly anomaly
    ) {

        return new ReplayedAnomalyResponse(
                anomaly.eventSequence(),
                anomaly.originalRecordedAt(),
                AnomalyMapper.toResponse(
                        anomaly.anomaly()
                )
        );
    }

    public static ReplayResponse toResponse(
            ReplayReport report
    ) {

        ReplayResult result = report.execution();

        AnomalyComparisonResult comparison =
                report.comparison();

        List<ReplayedAnomalyResponse> anomalies =
                result.detectedAnomalies()
                        .stream()
                        .map(ReplayMapper::toAnomalyResponse)
                        .toList();

        return new ReplayResponse(
                result.replayId(),
                result.incidentId(),
                result.symbol(),
                result.mode().name(),
                result.status().name(),
                result.startedAt(),
                result.completedAt(),
                result.executionDuration().toMillis(),
                result.totalEvents(),
                result.processedEvents(),
                result.failedEvents(),
                result.successRate(),
                result.eventsPerSecond(),
                report.isReproduced(),
                report.isExactMatch(),
                comparison.matchLevel().name(),
                comparison.differences(),
                AnomalyMapper.toResponse(
                        result.originalTrigger()
                ),
                anomalies
        );
    }
}