package com.marketpulse.sentinel.replay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class ReplaySpeedControllerTest {

    private AtomicLong time;

    private List<Long> sleepCalls;

    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {

        time = new AtomicLong(0);

        sleepCalls = new ArrayList<>();
    }

    private ReplaySpeedController controller(
            ReplayRequest request) {

        return new ReplaySpeedController(
                request,
                time::get,
                nanos -> {
                    sleepCalls.add(nanos);
                    time.addAndGet(nanos);
                }
        );
    }

    private ReplayEvent event(long offsetMillis) {

        Duration offset =
                Duration.ofMillis(offsetMillis);

        return new ReplayEvent(
                recorded(1, offsetMillis),
                offset,
                offset
        );
    }

    @Test
    void instantTargetIsZero() {

        ReplaySpeedController controller =
                controller(ReplayRequest.instant(id));

        assertEquals(
                Duration.ZERO,
                controller.calculateTargetOffset(
                        Duration.ofSeconds(10))
        );
    }

    @Test
    void realTimePreservesOffset() {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        assertEquals(
                Duration.ofSeconds(10),
                controller.calculateTargetOffset(
                        Duration.ofSeconds(10))
        );
    }

    @Test
    void acceleratedScalesOffset() {

        ReplaySpeedController controller =
                controller(
                        ReplayRequest.accelerated(id, 5));

        assertEquals(
                Duration.ofSeconds(2),
                controller.calculateTargetOffset(
                        Duration.ofSeconds(10))
        );
    }

    @Test
    void instantReplayDoesNotSleep()
            throws InterruptedException {

        ReplaySpeedController controller =
                controller(ReplayRequest.instant(id));

        controller.await(event(5000));

        assertTrue(sleepCalls.isEmpty());

        assertEquals(0L, time.get());
    }

    @Test
    void realTimeWaitsForTarget()
            throws InterruptedException {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        controller.await(event(1000));

        assertEquals(
                List.of(1_000_000_000L),
                sleepCalls
        );
    }

    @Test
    void acceleratedWaitsForScaledTarget()
            throws InterruptedException {

        ReplaySpeedController controller =
                controller(
                        ReplayRequest.accelerated(id, 2));

        controller.await(event(1000));

        assertEquals(
                List.of(500_000_000L),
                sleepCalls
        );
    }

    @Test
    void compensatesForProcessingOverhead()
            throws InterruptedException {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        controller.await(event(100));

        // Simulate 20 ms of processing.
        time.addAndGet(20_000_000L);

        controller.await(event(200));

        assertEquals(
                List.of(
                        100_000_000L,
                        80_000_000L
                ),
                sleepCalls
        );

        assertEquals(
                Duration.ofMillis(200),
                controller.elapsed()
        );
    }

    @Test
    void doesNotWaitWhenBehindSchedule()
            throws InterruptedException {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        time.addAndGet(500_000_000L);

        controller.await(event(200));

        assertTrue(sleepCalls.isEmpty());
    }

    @Test
    void doesNotWaitAtExactDeadline()
            throws InterruptedException {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        time.addAndGet(100_000_000L);

        controller.await(event(100));

        assertTrue(sleepCalls.isEmpty());
    }

    @Test
    void handlesEarlyWakeup()
            throws InterruptedException {

        ReplaySpeedController controller =
                new ReplaySpeedController(
                        ReplayRequest.realTime(id),
                        time::get,
                        nanos -> {

                            sleepCalls.add(nanos);

                            if (sleepCalls.size() == 1) {

                                time.addAndGet(nanos / 2);

                            } else {

                                time.addAndGet(nanos);
                            }
                        }
                );

        controller.await(event(100));

        assertEquals(
                List.of(
                        100_000_000L,
                        50_000_000L
                ),
                sleepCalls
        );

        assertEquals(
                Duration.ofMillis(100),
                controller.elapsed()
        );
    }

    @Test
    void rejectsNegativeOffset() {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        assertThrows(
                IllegalArgumentException.class,
                () -> controller.calculateTargetOffset(
                        Duration.ofSeconds(-1))
        );
    }

    @Test
    void rejectsNullOffset() {

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        assertThrows(
                NullPointerException.class,
                () -> controller.calculateTargetOffset(null)
        );
    }

    @Test
    void propagatesInterruptedException() {

        ReplaySpeedController controller =
                new ReplaySpeedController(
                        ReplayRequest.realTime(id),
                        time::get,
                        nanos -> {
                            throw new InterruptedException();
                        }
                );

        assertThrows(
                InterruptedException.class,
                () -> controller.await(event(1000))
        );
    }

    @Test
    void measuresRelativeElapsedTime() {

        time.set(5_000_000_000L);

        ReplaySpeedController controller =
                controller(ReplayRequest.realTime(id));

        time.addAndGet(200_000_000L);

        assertEquals(
                Duration.ofMillis(200),
                controller.elapsed()
        );
    }
}