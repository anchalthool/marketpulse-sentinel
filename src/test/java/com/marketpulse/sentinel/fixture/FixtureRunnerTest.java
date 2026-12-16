package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.replay.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.marketpulse.sentinel.fixture.FixtureTestData.*;

class FixtureRunnerTest {

    private final FixtureSerializer serializer =
            new FixtureSerializer();

    private final FixtureRunner runner =
            new FixtureRunner(
                    new HistoricalReplayEngine(),
                    serializer
            );

    @TempDir
    Path tempDir;

    @Test
    void passesWhenAnomaliesMatch() {

        FixtureValidationResult result =
                runner.run(fixture());

        assertTrue(result.passed());

        assertEquals(2, result.expectedCount());

        assertEquals(2, result.actualCount());

        assertEquals(0, result.missingCount());

        assertEquals(0, result.unexpectedCount());
    }

    @Test
    void ignoresAnomalyOrdering() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> reversed =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        Collections.reverse(reversed);

        RegressionFixture reordered =
                withExpectations(original, reversed);

        FixtureValidationResult result =
                runner.run(reordered);

        assertTrue(result.passed());

        assertEquals(0, result.missingCount());

        assertEquals(0, result.unexpectedCount());
    }

    @Test
    void detectsMissingAnomaly() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> expectations =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        ExpectedAnomaly nonexistent =
                new ExpectedAnomaly(
                        4,
                        AnomalyType.PRICE_SPIKE,
                        AnomalySeverity.CRITICAL,
                        "AAPL",
                        Map.of()
                );

        expectations.add(nonexistent);

        FixtureValidationResult result =
                runner.run(
                        withExpectations(
                                original,
                                expectations
                        )
                );

        assertFalse(result.passed());

        assertEquals(1, result.missingCount());

        assertEquals(0, result.unexpectedCount());

        assertTrue(
                result.missingAnomalies()
                        .contains(nonexistent)
        );
    }

    @Test
    void detectsUnexpectedAnomaly() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> expectations =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        ExpectedAnomaly removed =
                expectations.removeLast();

        FixtureValidationResult result =
                runner.run(
                        withExpectations(
                                original,
                                expectations
                        )
                );

        assertFalse(result.passed());

        assertEquals(0, result.missingCount());

        assertEquals(1, result.unexpectedCount());

        assertTrue(
                result.unexpectedAnomalies()
                        .contains(removed)
        );
    }

    @Test
    void detectsSeverityChanges() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> expectations =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        ExpectedAnomaly first =
                expectations.getFirst();

        AnomalySeverity changedSeverity =
                first.severity()
                        == AnomalySeverity.CRITICAL
                        ? AnomalySeverity.WARNING
                        : AnomalySeverity.CRITICAL;

        ExpectedAnomaly changed =
                new ExpectedAnomaly(
                        first.eventSequence(),
                        first.type(),
                        changedSeverity,
                        first.symbol(),
                        first.metadata()
                );

        expectations.set(0, changed);

        FixtureValidationResult result =
                runner.run(
                        withExpectations(
                                original,
                                expectations
                        )
                );

        assertFalse(result.passed());

        assertEquals(1, result.missingCount());

        assertEquals(1, result.unexpectedCount());

        assertEquals(
                result.expectedCount(),
                result.actualCount()
        );
    }

    @Test
    void detectsMetadataChanges() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> expectations =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        ExpectedAnomaly first =
                expectations.getFirst();

        Map<String, String> metadata =
                new HashMap<>(first.metadata());

        metadata.put("regressionTest", "changed");

        ExpectedAnomaly changed =
                new ExpectedAnomaly(
                        first.eventSequence(),
                        first.type(),
                        first.severity(),
                        first.symbol(),
                        metadata
                );

        expectations.set(0, changed);

        FixtureValidationResult result =
                runner.run(
                        withExpectations(
                                original,
                                expectations
                        )
                );

        assertFalse(result.passed());

        assertEquals(1, result.missingCount());

        assertEquals(1, result.unexpectedCount());
    }

    @Test
    void detectsEventSequenceChanges() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> expectations =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        ExpectedAnomaly first =
                expectations.getFirst();

        ExpectedAnomaly changed =
                new ExpectedAnomaly(
                        first.eventSequence() + 1,
                        first.type(),
                        first.severity(),
                        first.symbol(),
                        first.metadata()
                );

        expectations.set(0, changed);

        FixtureValidationResult result =
                runner.run(
                        withExpectations(
                                original,
                                expectations
                        )
                );

        assertFalse(result.passed());

        assertEquals(1, result.missingCount());

        assertEquals(1, result.unexpectedCount());
    }

    @Test
    void detectsDuplicateAnomalyFrequencyMismatch() {

        RegressionFixture original = fixture();

        List<ExpectedAnomaly> expectations =
                new ArrayList<>(
                        original.expectedAnomalies()
                );

        ExpectedAnomaly duplicate =
                expectations.getFirst();

        expectations.add(duplicate);

        FixtureValidationResult result =
                runner.run(
                        withExpectations(
                                original,
                                expectations
                        )
                );

        assertFalse(result.passed());

        assertEquals(3, result.expectedCount());

        assertEquals(2, result.actualCount());

        assertEquals(1, result.missingCount());

        assertEquals(0, result.unexpectedCount());

        assertEquals(
                duplicate,
                result.missingAnomalies().getFirst()
        );
    }

    @Test
    void failsWhenReplayIsCancelled() {

        RegressionFixture original = fixture();

        HistoricalReplayEngine cancelledEngine =
                mock(HistoricalReplayEngine.class);

        when(cancelledEngine.replay(
                any(MarketIncident.class),
                any(ReplayRequest.class)))
                .thenReturn(
                        execution(
                                ReplayStatus.CANCELLED,
                                4,
                                0,
                                0
                        )
                );

        FixtureRunner cancelledRunner =
                new FixtureRunner(
                        cancelledEngine,
                        serializer
                );

        RegressionFixture emptyExpectations =
                withExpectations(
                        original,
                        List.of()
                );

        FixtureValidationResult result =
                cancelledRunner.run(emptyExpectations);

        assertFalse(result.passed());

        assertEquals(
                ReplayStatus.CANCELLED,
                result.execution().status()
        );

        assertEquals(0, result.missingCount());

        assertEquals(0, result.unexpectedCount());
    }

    @Test
    void executesFixtureDirectlyFromJson()
            throws Exception {

        Path destination =
                tempDir.resolve("regression.json");

        serializer.write(
                fixture(),
                destination
        );

        FixtureValidationResult result =
                runner.run(destination);

        assertTrue(result.passed());

        assertEquals(
                4,
                result.execution().processedEvents()
        );

        assertEquals(2, result.actualCount());
    }
}