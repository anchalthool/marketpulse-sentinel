package com.marketpulse.sentinel.anomaly;

public enum AnomalyType {
    HIGH_LATENCY,
    DUPLICATE_TRADE,
    PRICE_SPIKE,
    STALE_FEED,
    OUT_OF_ORDER_EVENT,
    FEED_DISCONNECTED,
    QUEUE_OVERFLOW,
    CLOCK_SKEW
}