package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.IncidentStatus;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record RegressionFixture(

        int schemaVersion,

        UUID fixtureId,

        String name,

        Instant exportedAt,

        MarketIncident incident,

        List<ExpectedAnomaly> expectedAnomalies

) {

    public RegressionFixture {

        if (schemaVersion <= 0) {

            throw new IllegalArgumentException(
                    "Invalid schema version"
            );
        }

        Objects.requireNonNull(fixtureId);
        Objects.requireNonNull(name);
        Objects.requireNonNull(exportedAt);
        Objects.requireNonNull(incident);

        if (name.isBlank()) {

            throw new IllegalArgumentException(
                    "Fixture name cannot be blank"
            );
        }

        if (incident.status() != IncidentStatus.COMPLETED) {

            throw new IllegalArgumentException(
                    "Fixture requires a completed incident"
            );
        }

        expectedAnomalies =
                List.copyOf(expectedAnomalies);
    }

    public int eventCount() {

        return incident.eventCount();
    }

    public int expectedAnomalyCount() {

        return expectedAnomalies.size();
    }
}