package com.marketpulse.sentinel.api.dto;

import java.time.Instant;

public record ReplayedAnomalyResponse(

        long eventSequence,

        Instant originalRecordedAt,

        AnomalyResponse anomaly

) {}