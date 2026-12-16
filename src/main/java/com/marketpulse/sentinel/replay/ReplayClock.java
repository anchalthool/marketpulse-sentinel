package com.marketpulse.sentinel.replay;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class ReplayClock {

    private final Instant startTime;

    private Instant currentTime;

    private long elapsedNanos;

    public ReplayClock(Instant startTime) {

        this.startTime =
            Objects.requireNonNull(startTime);

        this.currentTime = startTime;

        this.elapsedNanos = 0;
    }

    public void advanceTo(Instant targetTime) {

        Objects.requireNonNull(targetTime);

        if (targetTime.isBefore(currentTime)) {

            throw new IllegalArgumentException(
                "Replay clock cannot move backward"
            );
        }

        long nextElapsedNanos =
            Duration.between(
                startTime,
                targetTime
            ).toNanos();

        currentTime = targetTime;

        elapsedNanos = nextElapsedNanos;
    }

    public Instant instant() {

        return currentTime;
    }

    public long nanoTime() {

        return elapsedNanos;
    }

    public Duration elapsed() {

        return Duration.ofNanos(elapsedNanos);
    }

    public Instant startTime() {

        return startTime;
    }
}