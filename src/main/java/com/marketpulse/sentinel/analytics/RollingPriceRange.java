package com.marketpulse.sentinel.analytics;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;

public class RollingPriceRange {

    private final int windowSize;
    private long index = -1;
    private record PricePoint(
            long index,
            BigDecimal price) {
    }
    private final Deque<PricePoint> maxDeque = new ArrayDeque<>();
    private final Deque<PricePoint> minDeque = new ArrayDeque<>();

    public RollingPriceRange(int windowSize) {

        if (windowSize <= 0) {
            throw new IllegalArgumentException(
                    "Window size must be positive");
        }

        this.windowSize = windowSize;
    }

    public void update(BigDecimal price) {

        index++;

        long expiredIndex = index - windowSize;

        // Remove expired prices
        while (!maxDeque.isEmpty()
                && maxDeque.peekFirst().index() <= expiredIndex) {

            maxDeque.removeFirst();
        }

        while (!minDeque.isEmpty()
                && minDeque.peekFirst().index() <= expiredIndex) {

            minDeque.removeFirst();
        }

        // Maintain decreasing order
        while (!maxDeque.isEmpty()
                && maxDeque.peekLast().price()
                        .compareTo(price) <= 0) {

            maxDeque.removeLast();
        }

        // Maintain increasing order
        while (!minDeque.isEmpty()
                && minDeque.peekLast().price()
                        .compareTo(price) >= 0) {

            minDeque.removeLast();
        }

        PricePoint point = new PricePoint(index, price);

        maxDeque.addLast(point);
        minDeque.addLast(point);
    }

    public BigDecimal getMax() {

        return maxDeque.isEmpty()
                ? null
                : maxDeque.peekFirst().price();
    }

    public BigDecimal getMin() {

        return minDeque.isEmpty()
                ? null
                : minDeque.peekFirst().price();
    }

    public BigDecimal getRange() {

        if (maxDeque.isEmpty()) {
            return null;
        }

        return getMax().subtract(getMin());
    }

    public boolean isReady() {
        return index >= windowSize - 1;
    }
}