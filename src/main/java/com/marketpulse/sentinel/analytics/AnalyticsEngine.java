package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.MarketEvent;

import java.util.HashMap;
import java.util.Map;

public class AnalyticsEngine {

    private final Map<String, StockAnalytics> stocks =
        new HashMap<>();

    public StockAnalytics process(MarketEvent event) {

        StockAnalytics analytics =
            stocks.computeIfAbsent(
                event.symbol(),
                symbol -> new StockAnalytics()
            );

        analytics.update(event).ifPresent(candle -> {
    System.out.println("Completed candle: " + candle);
});

        return analytics;
    }
}