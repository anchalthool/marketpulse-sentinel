package com.marketpulse.sentinel.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.Deque;

public class MovingAverage {

    private final int windowSize;

    private final Deque<BigDecimal> window;

    private BigDecimal sum = BigDecimal.ZERO;

    public MovingAverage(int windowSize) {

        if (windowSize <= 0) {
            throw new IllegalArgumentException(
                "Window size must be positive"
            );
        }

        this.windowSize = windowSize;
        this.window = new ArrayDeque<>();
    }

    public void add(BigDecimal price) {

        if (window.size() == windowSize) {
            BigDecimal oldest = window.removeFirst();

            sum = sum.subtract(oldest);
        }

        window.addLast(price);

        sum = sum.add(price);
    }

    public BigDecimal getAverage() {

        if (window.isEmpty()) {
            throw new IllegalStateException(
                "Window is empty"
            );
        }

        return sum.divide(
            BigDecimal.valueOf(window.size()),
            6,
            RoundingMode.HALF_UP
        );
    }

    public boolean isReady() {
        return window.size() == windowSize;
    }

    public int size() {
        return window.size();
    }
}