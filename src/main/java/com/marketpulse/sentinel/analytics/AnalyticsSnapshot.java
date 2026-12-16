package com.marketpulse.sentinel.analytics;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record AnalyticsSnapshot(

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

) {

    public AnalyticsSnapshot {

        Objects.requireNonNull(symbol, "Symbol is required");

        Objects.requireNonNull(lastPrice, "Price is required");

        Objects.requireNonNull(totalVolume, "Volume is required");

        Objects.requireNonNull(lastEventTime, "Event time is required");

        Objects.requireNonNull(updatedAt, "Update time is required");

        if (symbol.isBlank()) {

            throw new IllegalArgumentException(
                    "Symbol cannot be blank"
            );
        }

        if (lastPrice.signum() <= 0) {

            throw new IllegalArgumentException(
                    "Price must be positive"
            );
        }

        if (tradeCount <= 0) {

            throw new IllegalArgumentException(
                    "Trade count must be positive"
            );
        }

        if (totalVolume.signum() < 0) {

            throw new IllegalArgumentException(
                    "Volume cannot be negative"
            );
        }
    }
}