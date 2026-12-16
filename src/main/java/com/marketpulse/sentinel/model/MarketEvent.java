package com.marketpulse.sentinel.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.time.Duration;

public record MarketEvent(
    String exchange,
    String symbol,
    String tradeId,
    BigDecimal price,
    BigDecimal quantity,
    Instant eventTime,
    Instant receivedTime
) {
    public MarketEvent {
        Objects.requireNonNull(exchange, "Exchange is required");
        Objects.requireNonNull(symbol, "Symbol is required");
        Objects.requireNonNull(tradeId, "Trade ID is required");
        Objects.requireNonNull(price, "Price is required");
        Objects.requireNonNull(quantity, "Quantity is required");
        Objects.requireNonNull(eventTime, "Event time is required");
        Objects.requireNonNull(receivedTime, "Received time is required");

        if (price.signum() <= 0) {
            throw new IllegalArgumentException(
                "Price must be positive"
            );
        }

        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException(
                "Quantity must be positive"
            );
        }
    }
    public BigDecimal notionalValue() {
    return price.multiply(quantity);
}
public long observedDelayMillis() {
    return Duration.between(
        eventTime, receivedTime
    ).toMillis();
}
}