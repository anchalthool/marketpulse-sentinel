package com.marketpulse.sentinel.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AnalyticsResponse(

        String symbol,

        BigDecimal lastPrice,
        long tradeCount,

        BigDecimal sma20,
        BigDecimal sma50,
        BigDecimal sma200,

        BigDecimal vwap,
        BigDecimal totalVolume,

        Double volatility,

        BigDecimal rollingHigh,
        BigDecimal rollingLow,
        BigDecimal rollingRange,

        Instant lastEventTime,
        Instant updatedAt

) {}