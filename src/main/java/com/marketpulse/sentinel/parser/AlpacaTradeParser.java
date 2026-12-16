package com.marketpulse.sentinel.parser;

import com.marketpulse.sentinel.model.MarketEvent;
import tools.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;

public class AlpacaTradeParser {

    public MarketEvent parse(
        JsonNode event,
        Instant receivedTime
    ) {
        return new MarketEvent(
            event.required("x").asText(),
            event.required("S").asText(),
            event.required("i").asText(),
            new BigDecimal(event.required("p").asText()),
            new BigDecimal(event.required("s").asText()),
            Instant.parse(event.required("t").asText()),
            receivedTime
        );
    }
}