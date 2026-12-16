package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.persistence.*;
import com.marketpulse.sentinel.replay.HistoricalReplayEngine;

import java.nio.file.Path;
import java.util.UUID;

public class FixtureExportCheck {

    public static void main(String[] args)
            throws Exception {

        if (args.length != 1) {

            throw new IllegalArgumentException(
                    "Provide an incident UUID"
            );
        }

        UUID incidentId = UUID.fromString(args[0]);

        try (DatabaseConnection database =
                     new DatabaseConnection()) {

            IncidentRepository repository =
                    new PostgresIncidentRepository(database);

            FixtureSerializer serializer =
                    new FixtureSerializer();

            FixtureExporter exporter =
                    new FixtureExporter(
                            repository,
                            new HistoricalReplayEngine(),
                            serializer
                    );

            Path destination = Path.of(
                    "fixtures",
                    incidentId + ".json"
            );

            RegressionFixture fixture = exporter.export(
                    incidentId,
                    "market-incident-" + incidentId,
                    destination
            );

            System.out.println(
                    "\n===== FIXTURE EXPORT ====="
            );

            System.out.println(
                    "Fixture ID: " + fixture.fixtureId()
            );

            System.out.println(
                    "Incident ID: " + incidentId
            );

            System.out.println(
                    "Events: " + fixture.eventCount()
            );

            System.out.println(
                    "Expected anomalies: "
                            + fixture.expectedAnomalyCount()
            );

            System.out.println(
                    "Exported to: "
                            + destination.toAbsolutePath()
            );

            RegressionFixture restored =
                    serializer.read(destination);

            if (!fixture.equals(restored)) {

                throw new IllegalStateException(
                        "Fixture round-trip validation failed"
                );
            }

            System.out.println(
                    "Fixture export verification passed"
            );
        }
    }
}