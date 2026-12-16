package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.anomaly.AnomalyType;

public class IncidentRepositoryCheck {

    public static void main(String[] args)
            throws Exception {

        try (
            DatabaseConnection database =
                new DatabaseConnection()
        ) {

            IncidentRepository repository =
                new PostgresIncidentRepository(
                    database
                );

            System.out.println(
                "Total incidents: "
                + repository.count()
            );

            System.out.println(
                "Latest incidents: "
                + repository.findLatest(10).size()
            );

            System.out.println(
                "AAPL incidents: "
                + repository.findBySymbol(
                    "AAPL", 10
                ).size()
            );

            System.out.println(
                "Latency incidents: "
                + repository.findByAnomalyType(
                    AnomalyType.HIGH_LATENCY,
                    10
                ).size()
            );
        }
    }
}