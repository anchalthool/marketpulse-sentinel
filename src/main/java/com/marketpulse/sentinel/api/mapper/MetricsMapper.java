package com.marketpulse.sentinel.api.mapper;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;

import com.marketpulse.sentinel.api.dto.MarketMetricsResponse;
import com.marketpulse.sentinel.api.dto.PersistenceMetricsResponse;

public final class MetricsMapper {

    private MetricsMapper() {}

    public static MarketMetricsResponse toResponse(
            MarketMetrics metrics
    ) {

        long rejected = metrics.getRejected();
        long received = metrics.getReceived();

        double rejectionRate = received == 0
                ? 0.0
                : (double) rejected / received * 100.0;

        return new MarketMetricsResponse(
                received,
                metrics.getPublished(),
                metrics.getProcessed(),
                rejected,
                metrics.getFailed(),
                rejectionRate
        );
    }

    public static PersistenceMetricsResponse toResponse(
            PersistenceMetrics metrics
    ) {

        return new PersistenceMetricsResponse(
                metrics.getInserted(),
                metrics.getDuplicates(),
                metrics.getUnknown(),
                metrics.getRejected(),
                metrics.getFailed(),
                metrics.getBatches()
        );
    }
}