package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AnomalyDetectionEngine {

    private final AnomalyDetector duplicateDetector;

    private final List<AnomalyDetector> detectors;

    private final FeedHealthMonitor healthMonitor;

    public AnomalyDetectionEngine(
            FeedHealthMonitor healthMonitor) {

        this(
            new DuplicateTradeDetector(
                100_000,
                Duration.ofMinutes(5)
            ),

            List.of(
                new LatencyDetector(
                    500, 2000, 100
                ),

                new OutOfOrderDetector(
                    Duration.ofMillis(100)
                ),

                new PriceAnomalyDetector(
                    100, 3.0, 5.0
                )
            ),

            healthMonitor
        );
    }

    public AnomalyDetectionEngine(
            AnomalyDetector duplicateDetector,
            List<AnomalyDetector> detectors,
            FeedHealthMonitor healthMonitor) {

        this.duplicateDetector =
            Objects.requireNonNull(duplicateDetector);

        this.detectors = List.copyOf(detectors);

        this.healthMonitor =
            Objects.requireNonNull(healthMonitor);
    }

    public DetectionResult detect(MarketEvent event) {

        List<MarketAnomaly> anomalies =
            new ArrayList<>();

        Optional<MarketAnomaly> duplicate =
            duplicateDetector.detect(event);

        if (duplicate.isPresent()) {

            anomalies.add(duplicate.get());

        } else {

            for (AnomalyDetector detector : detectors) {

                detector.detect(event)
                    .ifPresent(anomalies::add);
            }
        }

        FeedHealth health =
            healthMonitor.recordObservation(
                event.symbol(),
                anomalies
            );

        return new DetectionResult(
            event.symbol(),
            anomalies,
            health
        );
    }
}