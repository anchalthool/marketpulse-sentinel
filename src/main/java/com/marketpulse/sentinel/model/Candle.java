package com.marketpulse.sentinel.model;

import java.math.BigDecimal;
import java.time.Instant;

public record Candle(
    String symbol,
    Instant windowStart,
    BigDecimal open,
    BigDecimal high,
    BigDecimal low,
    BigDecimal close,
    BigDecimal volume,
    long tradeCount
) {}