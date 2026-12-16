package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.replay.ReplayResult;
import com.marketpulse.sentinel.replay.ReplayStatus;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record FixtureValidationResult(

        UUID fixtureId,

        String fixtureName,

        ReplayResult execution,

        int expectedCount,

        int actualCount,

        List<ExpectedAnomaly> missingAnomalies,

        List<ExpectedAnomaly> unexpectedAnomalies

) {

    public FixtureValidationResult {

        Objects.requireNonNull(fixtureId);
        Objects.requireNonNull(fixtureName);
        Objects.requireNonNull(execution);

        if (expectedCount < 0 || actualCount < 0) {

            throw new IllegalArgumentException(
                    "Counts cannot be negative"
            );
        }

        missingAnomalies =
                List.copyOf(missingAnomalies);

        unexpectedAnomalies =
                List.copyOf(unexpectedAnomalies);
    }

    public boolean passed() {

        return execution.status() == ReplayStatus.COMPLETED
                && execution.failedEvents() == 0
                && execution.processedEvents()
                    == execution.totalEvents()
                && missingAnomalies.isEmpty()
                && unexpectedAnomalies.isEmpty();
    }

    public int missingCount() {

        return missingAnomalies.size();
    }

    public int unexpectedCount() {

        return unexpectedAnomalies.size();
    }
}