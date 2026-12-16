package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.analytics.AnalyticsEngine;
import com.marketpulse.sentinel.anomaly.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class ReplayExecutionContext {

    private final ReplayClock clock;

    private final AnalyticsEngine analyticsEngine;

    private final FeedHealthMonitor healthMonitor;

    private final AnomalyDetectionEngine anomalyEngine;

    public ReplayExecutionContext(Instant startTime) {

        this.clock = new ReplayClock(startTime);

        this.analyticsEngine = new AnalyticsEngine();

        this.healthMonitor = new FeedHealthMonitor(3, 5);

        DuplicateTradeDetector duplicateDetector =
                new DuplicateTradeDetector(
                        100_000,
                        Duration.ofMinutes(5),
                        clock::nanoTime
                );

        List<AnomalyDetector> detectors = List.of(

                new LatencyDetector(
                        500,
                        2000,
                        100
                ),

                new OutOfOrderDetector(
                        Duration.ofMillis(100)
                ),

                new PriceAnomalyDetector(
                        100,
                        3.0,
                        5.0
                )
        );

        this.anomalyEngine =
                new AnomalyDetectionEngine(
                        duplicateDetector,
                        detectors,
                        healthMonitor
                );
    }

    public ReplayClock clock() {

        return clock;
    }

    public AnalyticsEngine analyticsEngine() {

        return analyticsEngine;
    }

    public FeedHealthMonitor healthMonitor() {

        return healthMonitor;
    }

    public AnomalyDetectionEngine anomalyEngine() {

        return anomalyEngine;
    }
}