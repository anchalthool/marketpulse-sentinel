package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.persistence.DatabaseConnection;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.persistence.PostgresIncidentRepository;

import java.util.UUID;

public class ReplayServiceCheck {

    public static void main(String[] args)
            throws Exception {

        if (args.length != 1) {

            throw new IllegalArgumentException(
                    "Provide an incident UUID"
            );
        }

        UUID incidentId =
                UUID.fromString(args[0]);

        try (DatabaseConnection database =
                     new DatabaseConnection()) {

            IncidentRepository repository =
                    new PostgresIncidentRepository(
                            database
                    );

            ReplayService service =
                    new ReplayService(
                            repository,
                            new HistoricalReplayEngine(),
                            new AnomalyComparator()
                    );

            ReplayRequest request =
                    ReplayRequest.instant(incidentId);

            ReplayReport report =
                    service.replay(request);

            ReplayResult result =
                    report.execution();

            AnomalyComparisonResult comparison =
                    report.comparison();

            System.out.println(
                    "\n========== DATABASE REPLAY =========="
            );

            System.out.println(
                    "Incident ID: " + result.incidentId()
            );

            System.out.println(
                    "Replay ID: " + result.replayId()
            );

            System.out.println(
                    "Symbol: " + result.symbol()
            );

            System.out.println(
                    "Status: " + result.status()
            );

            System.out.println(
                    "Total events: " + result.totalEvents()
            );

            System.out.println(
                    "Processed events: "
                    + result.processedEvents()
            );

            System.out.println(
                    "Failed events: "
                    + result.failedEvents()
            );

            System.out.println(
                    "Detected anomalies: "
                    + result.anomalyCount()
            );

            System.out.println(
                    "Match level: "
                    + comparison.matchLevel()
            );

            System.out.println(
                    "Original anomaly reproduced: "
                    + report.isReproduced()
            );

            System.out.println(
                    "Exact match: "
                    + report.isExactMatch()
            );

            for (String difference :
                    comparison.differences()) {

                System.out.println(
                        "Difference: " + difference
                );
            }

            System.out.println(
                    "Execution duration: "
                    + result.executionDuration().toMillis()
                    + " ms"
            );

            System.out.println(
                    "====================================="
            );

            if (!report.isSuccessful()) {

                throw new IllegalStateException(
                        "Database replay failed"
                );
            }

            System.out.println(
                    "Database replay verification passed"
            );
        }
    }
}