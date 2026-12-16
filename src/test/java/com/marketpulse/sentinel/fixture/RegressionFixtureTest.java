package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.incident.IncidentStatus;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.fixture.FixtureTestData.*;

class RegressionFixtureTest {

    @Test
    void createsValidFixture() {

        RegressionFixture fixture = fixture();

        assertEquals(1, fixture.schemaVersion());

        assertNotNull(fixture.fixtureId());

        assertEquals(
                "AAPL-regression-test",
                fixture.name()
        );

        assertEquals(
                IncidentStatus.COMPLETED,
                fixture.incident().status()
        );
    }

    @Test
    void returnsCorrectEventCount() {

        assertEquals(4, fixture().eventCount());
    }

    @Test
    void returnsCorrectAnomalyCount() {

        assertEquals(
                2,
                fixture().expectedAnomalyCount()
        );
    }

    @Test
    void rejectsInvalidSchemaVersion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RegressionFixture(
                        0,
                        UUID.randomUUID(),
                        "test",
                        BASE,
                        completedIncident(),
                        List.of()
                )
        );
    }

    @Test
    void rejectsBlankName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RegressionFixture(
                        1,
                        UUID.randomUUID(),
                        "   ",
                        BASE,
                        completedIncident(),
                        List.of()
                )
        );
    }

    @Test
    void rejectsRecordingIncident() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RegressionFixture(
                        1,
                        UUID.randomUUID(),
                        "test",
                        BASE,
                        incident(IncidentStatus.RECORDING),
                        List.of()
                )
        );
    }

    @Test
    void rejectsFailedIncident() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new RegressionFixture(
                        1,
                        UUID.randomUUID(),
                        "test",
                        BASE,
                        incident(IncidentStatus.FAILED),
                        List.of()
                )
        );
    }

    @Test
    void rejectsNullIncident() {

        assertThrows(
                NullPointerException.class,
                () -> new RegressionFixture(
                        1,
                        UUID.randomUUID(),
                        "test",
                        BASE,
                        null,
                        List.of()
                )
        );
    }

    @Test
    void defensivelyCopiesExpectedAnomalies() {

        List<ExpectedAnomaly> expectations =
                new ArrayList<>();

        expectations.add(expectedLatency());

        RegressionFixture fixture =
                new RegressionFixture(
                        1,
                        UUID.randomUUID(),
                        "test",
                        BASE,
                        completedIncident(),
                        expectations
                );

        expectations.clear();

        assertEquals(
                1,
                fixture.expectedAnomalyCount()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> fixture.expectedAnomalies()
                        .clear()
        );
    }
}