package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;
import com.marketpulse.sentinel.api.dto.FeedHealthResponse;
import com.marketpulse.sentinel.api.dto.SymbolResponse;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HealthService {

    private final FeedHealthMonitor healthMonitor;

    private final SymbolService symbolService;

    public HealthService(
            FeedHealthMonitor healthMonitor,
            SymbolService symbolService
    ) {

        this.healthMonitor = healthMonitor;

        this.symbolService = symbolService;
    }

    public List<FeedHealthResponse> getAllHealth() {

        return symbolService.getSymbols()
                .stream()
                .map(SymbolResponse::symbol)
                .map(this::getHealth)
                .toList();
    }

    public FeedHealthResponse getHealth(
            String symbol
    ) {

        String normalizedSymbol =
                symbolService.requireSupported(symbol);

        var health =
                healthMonitor.getHealth(normalizedSymbol);

        return new FeedHealthResponse(
                normalizedSymbol,
                health.name()
        );
    }
}