package com.marketpulse.sentinel.api.dto;

import java.time.Instant;

public record RecordedEventResponse(

        long sequence,

        Instant recordedAt,

        TradeResponse event

) {}