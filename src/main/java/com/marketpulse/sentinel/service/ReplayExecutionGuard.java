package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.exception
        .ReplayCapacityExceededException;

import com.marketpulse.sentinel.api.exception
        .ReplayLimitExceededException;

import com.marketpulse.sentinel.incident.MarketIncident;

import com.marketpulse.sentinel.replay.ReplayRequest;
import com.marketpulse.sentinel.replay.ReplayTimeline;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.Semaphore;


@Component
public class ReplayExecutionGuard {

    public static final int MAX_CONCURRENT_REPLAYS = 2;

    public static final int MAX_REPLAY_EVENTS = 100_000;

    public static final Duration MAX_SCHEDULED_DURATION =
            Duration.ofSeconds(30);

    private final Semaphore semaphore =
            new Semaphore(MAX_CONCURRENT_REPLAYS);

    public void acquire() {

        if (!semaphore.tryAcquire()) {

            throw new ReplayCapacityExceededException(
                    "Maximum concurrent replay executions "
                    + "reached. Try again later."
            );
        }
    }

    public void release() {
        semaphore.release();
    }

    public void validateWorkload(
            MarketIncident incident,
            ReplayRequest request
    ) {

        if (incident.eventCount() > MAX_REPLAY_EVENTS) {

            throw new ReplayLimitExceededException(
                    "Incident exceeds maximum replay event "
                    + "count of " + MAX_REPLAY_EVENTS
            );
        }

        ReplayTimeline timeline =
                new ReplayTimeline(incident);

        Duration originalDuration =
                timeline.originalDuration();

        double originalSeconds =
                originalDuration.getSeconds()
                + originalDuration.getNano()
                / 1_000_000_000.0;

        double scheduledSeconds =
                switch (request.mode()) {

                    case INSTANT -> 0.0;

                    case REAL_TIME -> originalSeconds;

                    case ACCELERATED ->
                            originalSeconds
                            / request.speedMultiplier();
                };

        if (scheduledSeconds >
                MAX_SCHEDULED_DURATION.toSeconds()) {

            throw new ReplayLimitExceededException(
                    "Scheduled replay duration exceeds "
                    + MAX_SCHEDULED_DURATION.toSeconds()
                    + " seconds. Use INSTANT mode or "
                    + "increase the acceleration multiplier."
            );
        }
    }

    public int availablePermits() {
        return semaphore.availablePermits();
    }

    public int activeReplays() {

        return MAX_CONCURRENT_REPLAYS
                - semaphore.availablePermits();
    }
}