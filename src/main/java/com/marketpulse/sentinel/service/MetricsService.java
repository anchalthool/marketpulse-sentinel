package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;

import com.marketpulse.sentinel.api.dto.MarketMetricsResponse;
import com.marketpulse.sentinel.api.dto.PersistenceMetricsResponse;
import com.marketpulse.sentinel.api.dto.MetricsResponse;

import com.marketpulse.sentinel.api.mapper.MetricsMapper;

import org.springframework.stereotype.Service;

@Service
public class MetricsService {

    private final MarketMetrics marketMetrics;

    private final PersistenceMetrics persistenceMetrics;

    public MetricsService(
            MarketMetrics marketMetrics,
            PersistenceMetrics persistenceMetrics
    ) {

        this.marketMetrics = marketMetrics;

        this.persistenceMetrics = persistenceMetrics;
    }

    public MarketMetricsResponse getMarketMetrics() {

        return MetricsMapper.toResponse(marketMetrics);
    }

    public PersistenceMetricsResponse getPersistenceMetrics() {

        return MetricsMapper.toResponse(persistenceMetrics);
    }

    public MetricsResponse getMetrics() {

        return new MetricsResponse(
                getMarketMetrics(),
                getPersistenceMetrics()
        );
    }
}