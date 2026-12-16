package com.marketpulse.sentinel.analytics;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;

public class RollingVolatility {

    private final int windowSize;

    private final Deque<Double> returns =
        new ArrayDeque<>();

    private double previousPrice;

    private long count;
    private double mean;
    private double m2;

    public RollingVolatility(int windowSize) {

        if (windowSize < 2) {
            throw new IllegalArgumentException(
                "Window size must be at least 2"
            );
        }

        this.windowSize = windowSize;
    }

    public void update(BigDecimal price) {

        double currentPrice = price.doubleValue();

        if (previousPrice > 0) {

            double logReturn =
                Math.log(currentPrice / previousPrice);

            if (returns.size() == windowSize) {
                remove(returns.removeFirst());
            }

            returns.addLast(logReturn);

            add(logReturn);
        }

        previousPrice = currentPrice;
    }

    private void add(double value) {

        count++;

        double delta = value - mean;

        mean += delta / count;

        double delta2 = value - mean;

        m2 += delta * delta2;
    }

    private void remove(double value) {

        if (count <= 1) {
            count = 0;
            mean = 0;
            m2 = 0;
            return;
        }

        double oldMean = mean;

        count--;

        mean -= (value - oldMean) / count;

        m2 -= (value - oldMean) * (value - mean);
    }

    public Double getVolatility() {

        if (!isReady()) {
            return null;
        }

        double variance = m2 / (count - 1);

        return Math.sqrt(Math.max(0.0, variance));
    }

    public boolean isReady() {
        return returns.size() == windowSize;
    }
}