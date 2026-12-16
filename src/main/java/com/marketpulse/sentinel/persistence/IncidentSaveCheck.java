package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class IncidentSaveCheck {

    public static void main(String[] args)
            throws Exception {

        Instant now = Instant.now();

        MarketEvent event = new MarketEvent(
            "TEST",
            "TEST",
            UUID.randomUUID().toString(),
            new BigDecimal("250.123456"),
            new BigDecimal("100"),
            now.minusMillis(2500),
            now
        );

        MarketAnomaly anomaly = new MarketAnomaly(
            UUID.randomUUID(),
            AnomalyType.HIGH_LATENCY,
            AnomalySeverity.CRITICAL,
            "TEST",
            now,
            "Synthetic persistence verification",
            Map.of(
                "observedDelayMillis", "2500",
                "source", "SYNTHETIC_TEST"
            )
        );

        MarketIncident incident = new MarketIncident(
            UUID.randomUUID(),
            "TEST",
            anomaly,
            IncidentStatus.COMPLETED,
            now.minusSeconds(60),
            now.plusSeconds(60),
            List.of(
                new RecordedEvent(
                    1, event, now
                ),
                new RecordedEvent(
                    2, event, now.plusMillis(100)
                )
            )
        );

        try (
            DatabaseConnection database =
                new DatabaseConnection()
        ) {

            IncidentRepository repository =
                new PostgresIncidentRepository(
                    database
                );

            boolean firstInsert =
                repository.save(incident);

            boolean secondInsert =
                repository.save(incident);

            MarketIncident retrieved =
                repository.findById(
                    incident.incidentId()
                ).orElseThrow();

            System.out.println(
                "Incident ID: "
                + retrieved.incidentId()
            );

            System.out.println(
                "First insert: " + firstInsert
            );

            System.out.println(
                "Second insert: " + secondInsert
            );

            System.out.println(
                "Retrieved events: "
                + retrieved.eventCount()
            );

            System.out.println(
                "Retrieved metadata: "
                + retrieved.trigger().metadata()
            );

            System.out.println(
                "Retrieved price: "
                + retrieved.events()
                    .getFirst()
                    .event()
                    .price()
            );

            if (!firstInsert
                    || secondInsert
                    || retrieved.eventCount() != 2
                    || retrieved.events().getFirst()
                        .event().price()
                        .compareTo(event.price()) != 0
                    || !retrieved.trigger().metadata()
                        .equals(anomaly.metadata())) {

                throw new IllegalStateException(
                    "Persistence verification failed"
                );
            }

            System.out.println(
                "Persistence verification passed"
            );
        }
    }
}