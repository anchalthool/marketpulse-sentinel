package com.marketpulse.sentinel.analytics;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RollingPriceRangeTest {

    @Test
    void shouldRejectInvalidWindowSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RollingPriceRange(0)
        );
    }

    @Test
    void shouldReturnNullForEmptyWindow() {

        RollingPriceRange range = new RollingPriceRange(3);

        assertNull(range.getMax());
        assertNull(range.getMin());
        assertNull(range.getRange());
        assertFalse(range.isReady());
    }

    @Test
    void shouldCalculateCorrectHighAndLow() {

        RollingPriceRange range = new RollingPriceRange(3);

        range.update(new BigDecimal("100"));
        range.update(new BigDecimal("110"));
        range.update(new BigDecimal("95"));

        assertEquals(new BigDecimal("110"), range.getMax());
        assertEquals(new BigDecimal("95"), range.getMin());
        assertEquals(new BigDecimal("15"), range.getRange());

        assertTrue(range.isReady());
    }

    @Test
    void shouldRemoveExpiredMaximum() {

        RollingPriceRange range = new RollingPriceRange(3);

        range.update(new BigDecimal("110"));
        range.update(new BigDecimal("100"));
        range.update(new BigDecimal("105"));
        range.update(new BigDecimal("102"));

        assertEquals(new BigDecimal("105"), range.getMax());
        assertEquals(new BigDecimal("100"), range.getMin());
    }

    @Test
    void shouldRemoveExpiredMinimum() {

        RollingPriceRange range = new RollingPriceRange(3);

        range.update(new BigDecimal("90"));
        range.update(new BigDecimal("100"));
        range.update(new BigDecimal("105"));
        range.update(new BigDecimal("102"));

        assertEquals(new BigDecimal("105"), range.getMax());
        assertEquals(new BigDecimal("100"), range.getMin());
    }

    @Test
    void shouldHandleDuplicatePrices() {

        RollingPriceRange range = new RollingPriceRange(3);

        range.update(new BigDecimal("100"));
        range.update(new BigDecimal("100"));
        range.update(new BigDecimal("100"));
        range.update(new BigDecimal("100"));

        assertEquals(new BigDecimal("100"), range.getMax());
        assertEquals(new BigDecimal("100"), range.getMin());
        assertEquals(BigDecimal.ZERO, range.getRange());
    }

    @Test
    void shouldMatchBruteForceOverManyUpdates() {

        int windowSize = 100;

        RollingPriceRange range =
                new RollingPriceRange(windowSize);

        Deque<BigDecimal> window = new ArrayDeque<>();

        Random random = new Random(42);

        for (int i = 0; i < 10000; i++) {

            BigDecimal price = BigDecimal.valueOf(
                    90 + random.nextInt(21)
            );

            range.update(price);

            window.addLast(price);

            if (window.size() > windowSize) {
                window.removeFirst();
            }

            BigDecimal expectedMax = Collections.max(window);
            BigDecimal expectedMin = Collections.min(window);

            assertEquals(
                    expectedMax,
                    range.getMax(),
                    "Incorrect maximum at index " + i
            );

            assertEquals(
                    expectedMin,
                    range.getMin(),
                    "Incorrect minimum at index " + i
            );

            assertEquals(
                    expectedMax.subtract(expectedMin),
                    range.getRange()
            );
        }
    }
}