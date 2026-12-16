package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.replay.HistoricalReplayEngine;

import java.nio.file.Path;

public class FixtureRunCheck {

    public static void main(String[] args)
            throws Exception {

        if (args.length != 1) {

            throw new IllegalArgumentException(
                    "Provide the fixture JSON path"
            );
        }

        FixtureRunner runner = new FixtureRunner(
                new HistoricalReplayEngine(),
                new FixtureSerializer()
        );

        FixtureValidationResult result =
                runner.run(Path.of(args[0]));

        System.out.println(
                "\n===== REGRESSION REPORT ====="
        );

        System.out.println(
                "Fixture: " + result.fixtureName()
        );

        System.out.println(
                "Replay status: "
                        + result.execution().status()
        );

        System.out.println(
                "Processed events: "
                        + result.execution().processedEvents()
        );

        System.out.println(
                "Expected anomalies: "
                        + result.expectedCount()
        );

        System.out.println(
                "Actual anomalies: "
                        + result.actualCount()
        );

        System.out.println(
                "Missing anomalies: "
                        + result.missingCount()
        );

        System.out.println(
                "Unexpected anomalies: "
                        + result.unexpectedCount()
        );

        for (ExpectedAnomaly anomaly :
                result.missingAnomalies()) {

            System.out.println("MISSING: " + anomaly);
        }

        for (ExpectedAnomaly anomaly :
                result.unexpectedAnomalies()) {

            System.out.println("UNEXPECTED: " + anomaly);
        }

        System.out.println(
                "Result: "
                        + (result.passed() ? "PASS" : "FAIL")
        );

        if (!result.passed()) {

            throw new IllegalStateException(
                    "Regression detected"
            );
        }
    }
}