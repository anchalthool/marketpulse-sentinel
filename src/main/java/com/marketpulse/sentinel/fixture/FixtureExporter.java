package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.IncidentStatus;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.replay.*;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class FixtureExporter {

    private static final int SCHEMA_VERSION = 1;

    private final IncidentRepository repository;

    private final HistoricalReplayEngine replayEngine;

    private final FixtureSerializer serializer;

    public FixtureExporter(
            IncidentRepository repository,
            HistoricalReplayEngine replayEngine,
            FixtureSerializer serializer) {

        this.repository =
                Objects.requireNonNull(repository);

        this.replayEngine =
                Objects.requireNonNull(replayEngine);

        this.serializer =
                Objects.requireNonNull(serializer);
    }

    public RegressionFixture createFixture(
            UUID incidentId,
            String name) throws SQLException {

        Objects.requireNonNull(incidentId);

        MarketIncident incident = repository
                .findById(incidentId)
                .orElseThrow(
                        () -> new IncidentNotFoundException(
                                incidentId)
                );

        return createFixture(incident, name);
    }

    public RegressionFixture createFixture(
            MarketIncident incident,
            String name) {

        Objects.requireNonNull(incident);
        Objects.requireNonNull(name);

        if (name.isBlank()) {

            throw new IllegalArgumentException(
                    "Fixture name cannot be blank"
            );
        }

        if (incident.status() != IncidentStatus.COMPLETED) {

            throw new IllegalArgumentException(
                    "Only completed incidents can be exported"
            );
        }

        ReplayResult result = replayEngine.replay(
                incident,
                ReplayRequest.instant(
                        incident.incidentId())
        );

        if (result.status() != ReplayStatus.COMPLETED
                || result.failedEvents() != 0
                || result.processedEvents()
                    != result.totalEvents()) {

            throw new IllegalStateException(
                    "Baseline replay did not complete successfully"
            );
        }

        List<ExpectedAnomaly> expectedAnomalies =
                result.detectedAnomalies()
                        .stream()
                        .map(this::toExpectedAnomaly)
                        .toList();

        return new RegressionFixture(
                SCHEMA_VERSION,
                UUID.randomUUID(),
                name,
                Instant.now(),
                incident,
                expectedAnomalies
        );
    }

    public RegressionFixture export(
            UUID incidentId,
            String name,
            Path destination)
            throws SQLException, IOException {

        RegressionFixture fixture =
                createFixture(incidentId, name);

        serializer.write(fixture, destination);

        return fixture;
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