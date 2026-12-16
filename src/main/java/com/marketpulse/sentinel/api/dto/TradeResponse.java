package com.marketpulse.sentinel.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TradeResponse(

        String exchange,
        String symbol,
        String tradeId,

        BigDecimal price,
        BigDecimal quantity,
        BigDecimal notionalValue,

        Instant eventTime,
        Instant receivedTime,

        long observedDelayMillis

) {}