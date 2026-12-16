package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.replay.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class FixtureRunner {

    private final HistoricalReplayEngine replayEngine;

    private final FixtureSerializer serializer;

    public FixtureRunner(
            HistoricalReplayEngine replayEngine,
            FixtureSerializer serializer) {

        this.replayEngine =
                Objects.requireNonNull(replayEngine);

        this.serializer =
                Objects.requireNonNull(serializer);
    }

    public FixtureValidationResult run(Path source)
            throws IOException {

        RegressionFixture fixture =
                serializer.read(source);

        return run(fixture);
    }

    public FixtureValidationResult run(
            RegressionFixture fixture) {

        Objects.requireNonNull(fixture);

        ReplayResult result = replayEngine.replay(
                fixture.incident(),
                ReplayRequest.instant(
                        fixture.incident().incidentId())
        );

        List<ExpectedAnomaly> actual =
                result.detectedAnomalies()
                        .stream()
                        .map(this::toExpectedAnomaly)
                        .toList();

        List<ExpectedAnomaly> expected =
                fixture.expectedAnomalies();

        Map<ExpectedAnomaly, Integer> expectedCounts =
                frequencyMap(expected);

        Map<ExpectedAnomaly, Integer> actualCounts =
                frequencyMap(actual);

        List<ExpectedAnomaly> missing =
                difference(expectedCounts, actualCounts);

        List<ExpectedAnomaly> unexpected =
                difference(actualCounts, expectedCounts);

        return new FixtureValidationResult(
                fixture.fixtureId(),
                fixture.name(),
                result,
                expected.size(),
                actual.size(),
                missing,
                unexpected
        );
    }

    private Map<ExpectedAnomaly, Integer> frequencyMap(
            List<ExpectedAnomaly> anomalies) {

        Map<ExpectedAnomaly, Integer> counts =
                new LinkedHashMap<>();

        for (ExpectedAnomaly anomaly : anomalies) {

            counts.merge(
                    anomaly,
                    1,
                    Integer::sum
            );
        }

        return counts;
    }

    private List<ExpectedAnomaly> difference(
            Map<ExpectedAnomaly, Integer> left,
            Map<ExpectedAnomaly, Integer> right) {

        List<ExpectedAnomaly> differences =
                new ArrayList<>();

        for (Map.Entry<ExpectedAnomaly, Integer> entry
                : left.entrySet()) {

            ExpectedAnomaly anomaly = entry.getKey();

            int count = entry.getValue()
                    - right.getOrDefault(anomaly, 0);

            for (int i = 0; i < count; i++) {

                differences.add(anomaly);
            }
        }

        return List.copyOf(differences);
    }

    private ExpectedAnomaly toExpectedAnomaly(
            ReplayedAnomaly replayed) {

        return new ExpectedAnomaly(
                replayed.eventSequence(),
                replayed.anomaly().type(),
                replayed.anomaly().severity(),
                replayed.anomaly().symbol(),
                replayed.anomaly().metadata()
        );
    }
}