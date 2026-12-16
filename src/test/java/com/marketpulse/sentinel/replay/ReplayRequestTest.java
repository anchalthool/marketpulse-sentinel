package com.marketpulse.sentinel.replay;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ReplayRequestTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void instantFactory() {

        assertEquals(
                ReplayMode.INSTANT,
                ReplayRequest.instant(id).mode()
        );
    }

    @Test
    void realTimeFactory() {

        assertEquals(
                1.0,
                ReplayRequest.realTime(id).speedMultiplier()
        );
    }

    @Test
    void acceleratedFactory() {

        assertEquals(
                4.0,
                ReplayRequest.accelerated(id, 4)
                        .speedMultiplier()
        );
    }

    @Test
    void rejectsNullId() {

        assertThrows(
                NullPointerException.class,
                () -> ReplayRequest.instant(null)
        );
    }

    @Test
    void rejectsNullMode() {

        assertThrows(
                NullPointerException.class,
                () -> new ReplayRequest(id, null, 1)
        );
    }

    @Test
    void rejectsZero() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ReplayRequest(
                        id, ReplayMode.ACCELERATED, 0)
        );
    }

    @Test
    void rejectsNegative() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ReplayRequest(
                        id, ReplayMode.ACCELERATED, -2)
        );
    }

    @Test
    void rejectsNonFinite() {

        for (double v : new double[]{
                Double.NaN,
                Double.POSITIVE_INFINITY
        }) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> ReplayRequest.accelerated(id, v)
            );
        }
    }

    @Test
    void rejectsSlowAcceleration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ReplayRequest.accelerated(id, 1)
        );
    }

    @Test
    void rejectsInvalidFixedSpeed() {

        for (ReplayMode mode : List.of(
                ReplayMode.INSTANT,
                ReplayMode.REAL_TIME
        )) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new ReplayRequest(id, mode, 2)
            );
        }
    }
}