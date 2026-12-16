package com.marketpulse.sentinel.anomaly;

import java.util.Objects;

public class AnomalyEngineFactory {

    private final FeedHealthMonitor healthMonitor;

    public AnomalyEngineFactory(
            FeedHealthMonitor healthMonitor
    ) {

        this.healthMonitor =
                Objects.requireNonNull(healthMonitor);
    }

    public AnomalyDetectionEngine create() {

        return new AnomalyDetectionEngine(
                healthMonitor
        );
    }
}