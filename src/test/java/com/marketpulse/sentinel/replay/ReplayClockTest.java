package com.marketpulse.sentinel.replay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ReplayClockTest {

    private Instant startTime;

    private ReplayClock clock;

    @BeforeEach
    void setUp() {

        startTime =
                Instant.parse("2026-12-15T15:00:00Z");

        clock = new ReplayClock(startTime);
    }

    @Test
    void shouldInitializeAtStartTime() {

        assertEquals(startTime, clock.instant());

        assertEquals(startTime, clock.startTime());

        assertEquals(0L, clock.nanoTime());

        assertEquals(Duration.ZERO, clock.elapsed());
    }

    @Test
    void shouldAdvanceToFutureTime() {

        Instant target =
                startTime.plusSeconds(10);

        clock.advanceTo(target);

        assertEquals(target, clock.instant());

        assertEquals(
                Duration.ofSeconds(10),
                clock.elapsed()
        );
    }

    @Test
    void shouldTrackElapsedNanoseconds() {

        clock.advanceTo(
                startTime.plusMillis(250)
        );

        assertEquals(
                250_000_000L,
                clock.nanoTime()
        );
    }

    @Test
    void shouldSupportMultipleAdvancements() {

        clock.advanceTo(
                startTime.plusSeconds(5)
        );

        clock.advanceTo(
                startTime.plusSeconds(10)
        );

        clock.advanceTo(
                startTime.plusSeconds(15)
        );

        assertEquals(
                Duration.ofSeconds(15),
                clock.elapsed()
        );

        assertEquals(
                15_000_000_000L,
                clock.nanoTime()
        );
    }

    @Test
    void shouldAllowSameTimestamp() {

        clock.advanceTo(
                startTime.plusSeconds(5)
        );

        assertDoesNotThrow(() ->

                clock.advanceTo(
                        startTime.plusSeconds(5)
                )
        );

        assertEquals(
                Duration.ofSeconds(5),
                clock.elapsed()
        );
    }

    @Test
    void shouldRejectBackwardTime() {

        clock.advanceTo(
                startTime.plusSeconds(10)
        );

        assertThrows(
                IllegalArgumentException.class,

                () -> clock.advanceTo(
                        startTime.plusSeconds(5)
                )
        );
    }

    @Test
    void shouldPreserveStateAfterRejectedAdvancement() {

        Instant validTime =
                startTime.plusSeconds(10);

        clock.advanceTo(validTime);

        assertThrows(
                IllegalArgumentException.class,

                () -> clock.advanceTo(
                        startTime.plusSeconds(2)
                )
        );

        assertEquals(
                validTime,
                clock.instant()
        );

        assertEquals(
                Duration.ofSeconds(10),
                clock.elapsed()
        );
    }

    @Test
    void shouldRejectNullStartTime() {

        assertThrows(
                NullPointerException.class,

                () -> new ReplayClock(null)
        );
    }

    @Test
    void shouldRejectNullTargetTime() {

        assertThrows(
                NullPointerException.class,

                () -> clock.advanceTo(null)
        );
    }

    @Test
    void shouldMaintainIndependentClockInstances() {

        ReplayClock secondClock =
                new ReplayClock(startTime);

        clock.advanceTo(
                startTime.plusSeconds(60)
        );

        assertEquals(
                Duration.ofSeconds(60),
                clock.elapsed()
        );

        assertEquals(
                Duration.ZERO,
                secondClock.elapsed()
        );
    }

    @Test
    void shouldPreserveNanosecondPrecision() {

        clock.advanceTo(
                startTime.plusNanos(123)
        );

        assertEquals(
                123L,
                clock.nanoTime()
        );

        assertEquals(
                Duration.ofNanos(123),
                clock.elapsed()
        );
    }
}