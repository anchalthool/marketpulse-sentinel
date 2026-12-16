package com.marketpulse.sentinel.api.dto;

public record MarketMetricsResponse(

        long received,
        long published,
        long processed,
        long rejected,
        long failed,

        double rejectionRate

) {}