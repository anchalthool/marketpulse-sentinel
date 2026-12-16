package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class PriceAnomalyDetector implements AnomalyDetector {

    private final int windowSize;
    private final double warningThreshold;
    private final double criticalThreshold;

    private final Map<String, PriceState> stocks =
        new HashMap<>();

    private static class PriceState {

        double previousPrice;

        double sum;
        double sumSquares;

        final Deque<Double> returns =
            new ArrayDeque<>();
    }

    public PriceAnomalyDetector(
            int windowSize,
            double warningThreshold,
            double criticalThreshold) {

        if (windowSize < 2
                || !Double.isFinite(warningThreshold)
                || !Double.isFinite(criticalThreshold)
                || warningThreshold <= 0
                || criticalThreshold <= warningThreshold) {

            throw new IllegalArgumentException(
                "Invalid price anomaly configuration"
            );
        }

        this.windowSize = windowSize;
        this.warningThreshold = warningThreshold;
        this.criticalThreshold = criticalThreshold;
    }

    public Optional<MarketAnomaly> detect(
            MarketEvent event) {

        PriceState state = stocks.computeIfAbsent(
            event.symbol(),
            symbol -> new PriceState()
        );

        double currentPrice =
            event.price().doubleValue();

        if (!Double.isFinite(currentPrice)
                || currentPrice <= 0) {

            throw new IllegalArgumentException(
                "Invalid price for statistical analysis"
            );
        }

        if (state.previousPrice == 0) {

            state.previousPrice = currentPrice;

            return Optional.empty();
        }

        double previousPrice = state.previousPrice;

        double currentReturn =
            Math.log(currentPrice)
            - Math.log(previousPrice);

        Optional<MarketAnomaly> anomaly =
            Optional.empty();

        if (state.returns.size() == windowSize) {

            double mean =
                state.sum / windowSize;

            double variance = Math.max(
                0,
                (state.sumSquares
                    - state.sum * state.sum / windowSize)
                    / (windowSize - 1)
            );

            double standardDeviation =
                Math.sqrt(variance);

            if (standardDeviation > 1e-12) {

                double zScore =
                    (currentReturn - mean)
                    / standardDeviation;

                double absoluteZScore =
                    Math.abs(zScore);

                if (absoluteZScore >= warningThreshold) {

                    AnomalySeverity severity =
                        absoluteZScore >= criticalThreshold
                            ? AnomalySeverity.CRITICAL
                            : AnomalySeverity.WARNING;

                    anomaly = Optional.of(
                        new MarketAnomaly(
                            UUID.randomUUID(),
                            AnomalyType.PRICE_SPIKE,
                            severity,
                            event.symbol(),
                            Instant.now(),
                            "Unusual stock price movement",
                            Map.of(
                                "tradeId", event.tradeId(),
                                "previousPrice",
                                    String.valueOf(previousPrice),
                                "currentPrice",
                                    event.price().toPlainString(),
                                "logReturn",
                                    String.valueOf(currentReturn),
                                "zScore",
                                    String.valueOf(zScore),
                                "historicalMean",
                                    String.valueOf(mean),
                                "standardDeviation",
                                    String.valueOf(standardDeviation)
                            )
                        )
                    );
                }
            }
        }

        updateWindow(state, currentReturn);

        state.previousPrice = currentPrice;

        return anomaly;
    }

    private void updateWindow(
            PriceState state,
            double currentReturn) {

        if (state.returns.size() == windowSize) {

            double oldest =
                state.returns.removeFirst();

            state.sum -= oldest;

            state.sumSquares -= oldest * oldest;
        }

        state.returns.addLast(currentReturn);

        state.sum += currentReturn;

        state.sumSquares +=
            currentReturn * currentReturn;
    }
}