package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.*;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class ReplayTimelineTest {

    private ReplayTimeline timeline(RecordedEvent... events) {

        return new ReplayTimeline(
                incident(
                        List.of(events),
                        IncidentStatus.COMPLETED
                )
        );
    }

    @Test
    void sortsBySequence() {

        assertEquals(
                List.of(1L, 3L),
                timeline(recorded(3, 200), recorded(1, 0))
                        .events()
                        .stream()
                        .map(ReplayEvent::sequence)
                        .toList()
        );
    }

    @Test
    void firstOffsetZero() {

        assertEquals(
                Duration.ZERO,
                timeline(recorded(1, 100))
                        .events()
                        .getFirst()
                        .offsetFromStart()
        );
    }

    @Test
    void computesOffsets() {

        assertEquals(
                Duration.ofMillis(200),
                timeline(recorded(1, 100), recorded(2, 300))
                        .events()
                        .getLast()
                        .offsetFromStart()
        );
    }

    @Test
    void computesDelays() {

        assertEquals(
                Duration.ofMillis(50),
                timeline(
                        recorded(1, 0),
                        recorded(2, 100),
                        recorded(3, 150)
                ).events().getLast().delayFromPrevious()
        );
    }

    @Test
    void computesDuration() {

        assertEquals(
                Duration.ofMillis(300),
                timeline(recorded(1, 0), recorded(2, 300))
                        .originalDuration()
        );
    }

    @Test
    void emptyTimeline() {

        ReplayTimeline t = timeline();

        assertTrue(t.isEmpty());
        assertEquals(0, t.eventCount());
        assertEquals(Duration.ZERO, t.originalDuration());
    }

    @Test
    void rejectsDuplicateSequence() {

        assertThrows(
                IllegalArgumentException.class,
                () -> timeline(recorded(1, 0), recorded(1, 1))
        );
    }

    @Test
    void rejectsBackwardTime() {

        assertThrows(
                IllegalArgumentException.class,
                () -> timeline(recorded(1, 100), recorded(2, 0))
        );
    }

    @Test
    void allowsEqualTime() {

        assertEquals(
                Duration.ZERO,
                timeline(recorded(1, 0), recorded(2, 0))
                        .events()
                        .getLast()
                        .delayFromPrevious()
        );
    }

    @Test
    void immutableEvents() {

        assertThrows(
                UnsupportedOperationException.class,
                () -> timeline(recorded(1, 0)).events().clear()
        );
    }
}