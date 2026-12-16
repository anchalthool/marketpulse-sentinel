package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.replay.ReplayStatus;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.fixture.FixtureTestData.*;

class FixtureValidationResultTest {

    @Test
    void passesSuccessfulMatchingReplay() {

        FixtureValidationResult result =
                new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.COMPLETED,
                                4,
                                4,
                                0
                        ),
                        0,
                        0,
                        List.of(),
                        List.of()
                );

        assertTrue(result.passed());

        assertEquals(0, result.missingCount());

        assertEquals(0, result.unexpectedCount());
    }

    @Test
    void failsWhenAnomaliesAreMissing() {

        FixtureValidationResult result =
                new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.COMPLETED,
                                4,
                                4,
                                0
                        ),
                        1,
                        0,
                        List.of(expectedLatency()),
                        List.of()
                );

        assertFalse(result.passed());

        assertEquals(1, result.missingCount());
    }

    @Test
    void failsWhenUnexpectedAnomaliesExist() {

        FixtureValidationResult result =
                new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.COMPLETED,
                                4,
                                4,
                                0
                        ),
                        0,
                        1,
                        List.of(),
                        List.of(expectedLatency())
                );

        assertFalse(result.passed());

        assertEquals(1, result.unexpectedCount());
    }

    @Test
    void failsWhenReplayFails() {

        FixtureValidationResult result =
                new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.FAILED,
                                4,
                                2,
                                1
                        ),
                        0,
                        0,
                        List.of(),
                        List.of()
                );

        assertFalse(result.passed());
    }

    @Test
    void failsWhenNotAllEventsAreProcessed() {

        FixtureValidationResult result =
                new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.COMPLETED,
                                4,
                                3,
                                0
                        ),
                        0,
                        0,
                        List.of(),
                        List.of()
                );

        assertFalse(result.passed());
    }

    @Test
    void rejectsNegativeCounts() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.COMPLETED,
                                4,
                                4,
                                0
                        ),
                        -1,
                        0,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void defensivelyCopiesDifferenceLists() {

        List<ExpectedAnomaly> missing =
                new ArrayList<>();

        missing.add(expectedLatency());

        List<ExpectedAnomaly> unexpected =
                new ArrayList<>();

        unexpected.add(expectedLatency());

        FixtureValidationResult result =
                new FixtureValidationResult(
                        UUID.randomUUID(),
                        "test",
                        execution(
                                ReplayStatus.COMPLETED,
                                4,
                                4,
                                0
                        ),
                        1,
                        1,
                        missing,
                        unexpected
                );

        missing.clear();

        unexpected.clear();

        assertEquals(1, result.missingCount());

        assertEquals(1, result.unexpectedCount());

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.missingAnomalies().clear()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.unexpectedAnomalies().clear()
        );
    }
}