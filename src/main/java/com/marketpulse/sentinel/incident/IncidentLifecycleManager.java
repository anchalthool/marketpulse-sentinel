package com.marketpulse.sentinel.incident;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class IncidentLifecycleManager
        implements Runnable {

    private final IncidentRecorder recorder;

    private final Consumer<MarketIncident>
        completedIncidentHandler;

    private final Clock clock;

    public IncidentLifecycleManager(
            IncidentRecorder recorder,
            Consumer<MarketIncident> handler) {

        this(
            recorder,
            handler,
            Clock.systemUTC()
        );
    }

    public IncidentLifecycleManager(
            IncidentRecorder recorder,
            Consumer<MarketIncident> handler,
            Clock clock) {

        this.recorder =
            Objects.requireNonNull(recorder);

        this.completedIncidentHandler =
            Objects.requireNonNull(handler);

        this.clock =
            Objects.requireNonNull(clock);
    }

    @Override
    public void run() {

        try {

            Instant now = clock.instant();

            List<MarketIncident> completed =
                recorder.completeExpiredIncidents(now);

            for (MarketIncident incident : completed) {

                try {

                    completedIncidentHandler.accept(
                        incident
                    );

                } catch (RuntimeException e) {

                    System.err.println(
                        "Incident handling failed: "
                        + incident.incidentId()
                        + " | "
                        + e.getMessage()
                    );
                }
            }

        } catch (RuntimeException e) {

            System.err.println(
                "Incident lifecycle check failed: "
                + e.getMessage()
            );
        }
    }
}