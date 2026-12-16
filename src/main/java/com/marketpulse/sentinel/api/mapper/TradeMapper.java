package com.marketpulse.sentinel.api.mapper;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.api.dto.TradeResponse;

public final class TradeMapper {

    private TradeMapper() {}

    public static TradeResponse toResponse(
            MarketEvent event
    ) {

        return new TradeResponse(
                event.exchange(),
                event.symbol(),
                event.tradeId(),
                event.price(),
                event.quantity(),
                event.notionalValue(),
                event.eventTime(),
                event.receivedTime(),
                event.observedDelayMillis()
        );
    }
}