package com.marketpulse.sentinel.api.dto;

import java.util.List;

public record ListResponse<T>(

        List<T> items,
        int count,
        int limit

) {

    public ListResponse {

        items = List.copyOf(items);

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Limit must be positive"
            );
        }

        if (count != items.size()) {
            throw new IllegalArgumentException(
                    "Count must match items size"
            );
        }

        if (count > limit) {
            throw new IllegalArgumentException(
                    "Count cannot exceed limit"
            );
        }
    }

    public static <T> ListResponse<T> of(
            List<T> items,
            int limit
    ) {

        return new ListResponse<>(
                items,
                items.size(),
                limit
        );
    }
}