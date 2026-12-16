package com.marketpulse.sentinel.analytics;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RollingVolatilityTest {

    private static final double TOLERANCE = 1e-10;

    private double calculateExpectedVolatility(double[] prices) {

        double[] returns = new double[prices.length - 1];

        double sum = 0.0;

        for (int i = 1; i < prices.length; i++) {

            returns[i - 1] =
                    Math.log(prices[i] / prices[i - 1]);

            sum += returns[i - 1];
        }

        double mean = sum / returns.length;

        double squaredDifference = 0.0;

        for (double value : returns) {

            double difference = value - mean;

            squaredDifference += difference * difference;
        }

        return Math.sqrt(
                squaredDifference / (returns.length - 1)
        );
    }

    @Test
    void shouldRejectInvalidWindowSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RollingVolatility(1)
        );
    }

    @Test
    void shouldReturnNullBeforeWindowIsFull() {

        RollingVolatility volatility = new RollingVolatility(3);

        volatility.update(new BigDecimal("100"));
        volatility.update(new BigDecimal("105"));

        assertFalse(volatility.isReady());
        assertNull(volatility.getVolatility());
    }

    @Test
    void shouldReturnZeroForConstantPrices() {

        RollingVolatility volatility = new RollingVolatility(3);

        for (int i = 0; i < 4; i++) {
            volatility.update(new BigDecimal("100"));
        }

        assertTrue(volatility.isReady());

        assertEquals(
                0.0,
                volatility.getVolatility(),
                TOLERANCE
        );
    }

    @Test
    void shouldCalculateCorrectVolatility() {

        RollingVolatility volatility = new RollingVolatility(3);

        double[] prices = {100, 105, 98, 110};

        for (double price : prices) {
            volatility.update(BigDecimal.valueOf(price));
        }

        double expected = calculateExpectedVolatility(prices);

        assertEquals(
                expected,
                volatility.getVolatility(),
                TOLERANCE
        );
    }

    @Test
    void shouldRemoveOldestReturnWhenWindowIsFull() {

        RollingVolatility volatility = new RollingVolatility(3);

        double[] prices = {100, 105, 98, 110, 103};

        for (double price : prices) {
            volatility.update(BigDecimal.valueOf(price));
        }

        double[] remainingPrices = {105, 98, 110, 103};

        double expected =
                calculateExpectedVolatility(remainingPrices);

        assertEquals(
                expected,
                volatility.getVolatility(),
                TOLERANCE
        );
    }

    @Test
    void shouldMatchReferenceAlgorithmOverManyUpdates() {

        int windowSize = 100;

        RollingVolatility volatility =
                new RollingVolatility(windowSize);

        Random random = new Random(42);

        double[] prices = new double[10000];

        for (int i = 0; i < prices.length; i++) {

            prices[i] = 90 + random.nextDouble() * 20;

            volatility.update(BigDecimal.valueOf(prices[i]));

            if (i >= windowSize) {

                double[] window = new double[windowSize + 1];

                System.arraycopy(
                        prices,
                        i - windowSize,
                        window,
                        0,
                        windowSize + 1
                );

                double expected =
                        calculateExpectedVolatility(window);

                assertEquals(
                        expected,
                        volatility.getVolatility(),
                        TOLERANCE,
                        "Incorrect volatility at index " + i
                );
            }
        }
    }
}