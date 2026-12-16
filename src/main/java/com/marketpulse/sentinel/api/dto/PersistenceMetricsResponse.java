package com.marketpulse.sentinel.api.dto;

public record PersistenceMetricsResponse(

        long inserted,
        long duplicates,
        long unknown,
        long rejected,
        long failed,
        long batches

) {}