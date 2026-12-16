package com.marketpulse.sentinel.metrics;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public class AnomalyMetrics {

    private final Map<AnomalyType, AtomicLong> counts = new EnumMap<>(AnomalyType.class);

    private final AtomicLong total = new AtomicLong();

    private final AtomicLong critical = new AtomicLong();

    public AnomalyMetrics() {

        for (AnomalyType type : AnomalyType.values()) {

            counts.put(type, new AtomicLong());
        }
    }

    public void record(MarketAnomaly anomaly) {

        counts.get(anomaly.type()).incrementAndGet();

        total.incrementAndGet();

        if (anomaly.severity() == AnomalySeverity.CRITICAL) {

            critical.incrementAndGet();
        }
    }

    public long getCount(AnomalyType type) {

        return counts.get(type).get();
    }

    public long getTotal() {

        return total.get();
    }

    public long getCritical() {

        return critical.get();
    }
}