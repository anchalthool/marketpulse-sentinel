package com.marketpulse.sentinel.incident;

import com.marketpulse.sentinel.persistence.IncidentPersistenceQueue;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import java.util.Objects;
import java.util.function.Consumer;

public class IncidentPersistenceHandler
        implements Consumer<MarketIncident> {

    private final IncidentPersistenceQueue queue;

    private final IncidentPersistenceMetrics metrics;

    public IncidentPersistenceHandler(
            IncidentPersistenceQueue queue,
            IncidentPersistenceMetrics metrics
    ) {

        this.queue = Objects.requireNonNull(queue);

        this.metrics = Objects.requireNonNull(metrics);
    }

    @Override
    public void accept(MarketIncident incident) {

        Objects.requireNonNull(incident);

        if (queue.publish(incident)) {

            metrics.recordQueued();

            System.out.println(
                    "[INCIDENT QUEUED]"
                            + " | ID: " + incident.incidentId()
                            + " | Symbol: " + incident.symbol()
                            + " | Trigger: " + incident.trigger().type()
                            + " | Status: " + incident.status()
                            + " | Events: " + incident.eventCount()
            );

        } else {

            metrics.recordRejected();

            System.err.println(
                    "[INCIDENT REJECTED]"
                            + " | ID: " + incident.incidentId()
                            + " | Symbol: " + incident.symbol()
                            + " | Persistence queue full"
            );
        }
    }
}