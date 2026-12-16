package com.marketpulse.sentinel.api.dto;

public record MetricsResponse(

        MarketMetricsResponse market,

        PersistenceMetricsResponse persistence

) {
}