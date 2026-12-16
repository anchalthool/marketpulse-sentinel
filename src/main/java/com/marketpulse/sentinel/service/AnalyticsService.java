package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.api.dto.AnalyticsResponse;
import com.marketpulse.sentinel.api.mapper.AnalyticsMapper;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AnalyticsService {

    private final AnalyticsRegistry analyticsRegistry;

    private final SymbolService symbolService;

    public AnalyticsService(
            AnalyticsRegistry analyticsRegistry,
            SymbolService symbolService
    ) {

        this.analyticsRegistry = analyticsRegistry;

        this.symbolService = symbolService;
    }

    public List<AnalyticsResponse> getAllAnalytics() {

        return analyticsRegistry
                .getAllSnapshots()
                .stream()
                .map(AnalyticsMapper::toResponse)
                .toList();
    }

    public Optional<AnalyticsResponse> getAnalytics(
            String symbol
    ) {

        String normalizedSymbol =
                symbolService.requireSupported(symbol);

        return analyticsRegistry
                .getSnapshot(normalizedSymbol)
                .map(AnalyticsMapper::toResponse);
    }
}