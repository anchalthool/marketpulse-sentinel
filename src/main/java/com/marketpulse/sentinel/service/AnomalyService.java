package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.api.dto.AnomalySummaryResponse;
import com.marketpulse.sentinel.api.mapper.AnomalyMapper;

import org.springframework.stereotype.Service;

@Service
public class AnomalyService {

    private final AnomalyMetrics anomalyMetrics;

    public AnomalyService(
            AnomalyMetrics anomalyMetrics
    ) {
        this.anomalyMetrics = anomalyMetrics;
    }

    public AnomalySummaryResponse getSummary() {

        return AnomalyMapper.toSummary(
                anomalyMetrics
        );
    }
}