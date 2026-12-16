package com.marketpulse.sentinel.replay;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public final class ReplaySpeedController {

    private final ReplayRequest request;

    private final LongSupplier nanoClock;

    private final NanoSleeper sleeper;

    private final long startNanos;

    public ReplaySpeedController(ReplayRequest request) {

        this(
                request,
                System::nanoTime,
                TimeUnit.NANOSECONDS::sleep
        );
    }

    public ReplaySpeedController(
            ReplayRequest request,
            LongSupplier nanoClock,
            NanoSleeper sleeper) {

        this.request = Objects.requireNonNull(request);

        this.nanoClock = Objects.requireNonNull(nanoClock);

        this.sleeper = Objects.requireNonNull(sleeper);

        this.startNanos = nanoClock.getAsLong();
    }

    public Duration calculateTargetOffset(
            Duration originalOffset) {

        Objects.requireNonNull(originalOffset);

        if (originalOffset.isNegative()) {

            throw new IllegalArgumentException(
                    "Offset cannot be negative"
            );
        }

        return switch (request.mode()) {

            case INSTANT -> Duration.ZERO;

            case REAL_TIME -> originalOffset;

            case ACCELERATED -> Duration.ofNanos(
                    (long) (
                            originalOffset.toNanos()
                            / request.speedMultiplier()
                    )
            );
        };
    }

    public void await(ReplayEvent event)
            throws InterruptedException {

        Objects.requireNonNull(event);

        if (Thread.currentThread().isInterrupted()) {

            throw new InterruptedException(
                    "Replay interrupted"
            );
        }

        if (request.mode() == ReplayMode.INSTANT) {

            return;
        }

        long targetNanos = calculateTargetOffset(
                event.offsetFromStart()
        ).toNanos();

        while (true) {

            if (Thread.currentThread().isInterrupted()) {

                throw new InterruptedException(
                        "Replay interrupted"
                );
            }

            long elapsedNanos =
                    nanoClock.getAsLong() - startNanos;

            long remainingNanos =
                    targetNanos - elapsedNanos;

            if (remainingNanos <= 0) {

                return;
            }

            sleeper.sleep(remainingNanos);
        }
    }

    public Duration elapsed() {

        return Duration.ofNanos(
                nanoClock.getAsLong() - startNanos
        );
    }
}