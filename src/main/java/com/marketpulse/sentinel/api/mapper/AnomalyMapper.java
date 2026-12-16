package com.marketpulse.sentinel.api.mapper;

import com.marketpulse.sentinel.anomaly.MarketAnomaly;
import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.FeedHealth;

import com.marketpulse.sentinel.metrics.AnomalyMetrics;

import com.marketpulse.sentinel.api.dto.AnomalyResponse;
import com.marketpulse.sentinel.api.dto.AnomalySummaryResponse;
import com.marketpulse.sentinel.api.dto.FeedHealthResponse;

import java.util.LinkedHashMap;
import java.util.Map;

public final class AnomalyMapper {

    private AnomalyMapper() {}

    public static AnomalyResponse toResponse(
            MarketAnomaly anomaly
    ) {

        return new AnomalyResponse(
                anomaly.anomalyId(),
                anomaly.type().name(),
                anomaly.severity().name(),
                anomaly.symbol(),
                anomaly.detectedAt(),
                anomaly.description(),
                anomaly.metadata()
        );
    }

    public static AnomalySummaryResponse toSummary(
            AnomalyMetrics metrics
    ) {

        Map<String, Long> counts =
                new LinkedHashMap<>();

        for (AnomalyType type : AnomalyType.values()) {

            counts.put(
                    type.name(),
                    metrics.getCount(type)
            );
        }

        return new AnomalySummaryResponse(
                metrics.getTotal(),
                metrics.getCritical(),
                counts
        );
    }

    public static FeedHealthResponse toHealthResponse(
            String symbol,
            FeedHealth health
    ) {

        return new FeedHealthResponse(
                symbol,
                health.name()
        );
    }
}