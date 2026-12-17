package com.marketpulse.sentinel.anomaly;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class FeedHealthMonitor {

    private final int warningLimit;
    private final int recoveryLimit;

    private final Map<String, HealthState> states = new ConcurrentHashMap<>();

    private record HealthState(
            FeedHealth health,
            int consecutiveWarnings,
            int consecutiveNormal) {
    }

    public FeedHealthMonitor(
            int warningLimit,
            int recoveryLimit) {

        if (warningLimit <= 0 || recoveryLimit <= 0) {
            throw new IllegalArgumentException(
                    "Limits must be positive");
        }

        this.warningLimit = warningLimit;
        this.recoveryLimit = recoveryLimit;
    }

    public FeedHealth recordObservation(
            String symbol,
            List<MarketAnomaly> anomalies) {

        HealthState updated = states.compute(
                symbol,
                (key, previous) -> {

                    if (previous == null) {
                        previous = new HealthState(
                                FeedHealth.HEALTHY, 0, 0);
                    }

                    boolean critical = anomalies.stream()
                            .anyMatch(anomaly -> anomaly.severity() == AnomalySeverity.CRITICAL);

                    boolean warning = anomalies.stream()
                            .anyMatch(anomaly -> anomaly.severity() == AnomalySeverity.WARNING);

                    if (critical) {

                        return new HealthState(
                                FeedHealth.CRITICAL,
                                warningLimit,
                                0);
                    }

                    if (warning) {

                        int warnings = Math.min(
                                warningLimit,
                                previous.consecutiveWarnings() + 1L) == warningLimit
                                        ? warningLimit
                                        : previous.consecutiveWarnings() + 1;

                        FeedHealth health = warnings >= warningLimit
                                || previous.health() == FeedHealth.CRITICAL
                                        ? FeedHealth.CRITICAL
                                        : FeedHealth.DEGRADED;

                        return new HealthState(
                                health, warnings, 0);
                    }

                    if (previous.health() == FeedHealth.HEALTHY) {

                        return new HealthState(
                                FeedHealth.HEALTHY, 0, 0);
                    }

                    int normal = previous.consecutiveNormal() + 1;

                    if (normal >= recoveryLimit) {

                        return new HealthState(
                                FeedHealth.HEALTHY, 0, 0);
                    }

                    return new HealthState(
                            FeedHealth.RECOVERING,
                            0,
                            normal);
                });

        return updated.health();
    }

    public void markConnecting(String symbol) {

        states.put(
                symbol,
                new HealthState(
                        FeedHealth.RECOVERING,
                        0,
                        0));
    }

    public void markDisconnected(String symbol) {

        states.put(
                symbol,
                new HealthState(
                        FeedHealth.CRITICAL,
                        warningLimit,
                        0));
    }

    public FeedHealth getHealth(String symbol) {

        HealthState state = states.get(symbol);

        return state == null
                ? FeedHealth.HEALTHY
                : state.health();
    }
}