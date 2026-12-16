package com.marketpulse.sentinel.analytics;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MovingAverageTest {

    @Test
    void shouldCalculateAverage() {

        MovingAverage sma = new MovingAverage(3);

        sma.add(new BigDecimal("100"));
        sma.add(new BigDecimal("200"));
        sma.add(new BigDecimal("300"));

        assertEquals(
                new BigDecimal("200.000000"),
                sma.getAverage()
        );
    }

    @Test
    void shouldRemoveOldestPriceWhenWindowIsFull() {

        MovingAverage sma = new MovingAverage(3);

        sma.add(new BigDecimal("100"));
        sma.add(new BigDecimal("200"));
        sma.add(new BigDecimal("300"));
        sma.add(new BigDecimal("400"));

        assertEquals(
                new BigDecimal("300.000000"),
                sma.getAverage()
        );

        assertEquals(3, sma.size());
    }

    @Test
    void shouldNotBeReadyBeforeWindowIsFull() {

        MovingAverage sma = new MovingAverage(3);

        sma.add(new BigDecimal("100"));

        assertFalse(sma.isReady());
    }

    @Test
    void shouldBeReadyWhenWindowIsFull() {

        MovingAverage sma = new MovingAverage(2);

        sma.add(new BigDecimal("100"));
        sma.add(new BigDecimal("200"));

        assertTrue(sma.isReady());
    }

    @Test
    void shouldRejectInvalidWindowSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new MovingAverage(0)
        );
    }

    @Test
    void shouldThrowExceptionForEmptyWindow() {

        MovingAverage sma = new MovingAverage(3);

        assertThrows(
                IllegalStateException.class,
                sma::getAverage
        );
    }
}