package com.marketpulse.sentinel.api.mapper;

import com.marketpulse.sentinel.analytics.AnalyticsSnapshot;
import com.marketpulse.sentinel.api.dto.AnalyticsResponse;

public final class AnalyticsMapper {

    private AnalyticsMapper() {}

    public static AnalyticsResponse toResponse(
            AnalyticsSnapshot snapshot
    ) {

        return new AnalyticsResponse(
                snapshot.symbol(),
                snapshot.lastPrice(),
                snapshot.tradeCount(),
                snapshot.sma20(),
                snapshot.sma50(),
                snapshot.sma200(),
                snapshot.vwap(),
                snapshot.totalVolume(),
                snapshot.volatility(),
                snapshot.rollingHigh(),
                snapshot.rollingLow(),
                snapshot.rollingRange(),
                snapshot.lastEventTime(),
                snapshot.updatedAt()
        );
    }
}