package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class IncidentDatabaseWriter implements Runnable {

    private final IncidentPersistenceQueue queue;

    private final IncidentRepository repository;

    private final IncidentPersistenceMetrics metrics;

    private static final int MAX_ATTEMPTS = 4;

    private static final long INITIAL_BACKOFF_MS = 500;

    private volatile boolean running = true;

    public IncidentDatabaseWriter(
            IncidentPersistenceQueue queue,
            IncidentRepository repository,
            IncidentPersistenceMetrics metrics) {

        this.queue = Objects.requireNonNull(queue);

        this.repository = Objects.requireNonNull(repository);

        this.metrics = Objects.requireNonNull(metrics);
    }

    @Override
    public void run() {

        MarketIncident currentIncident = null;

        try {

            while (running || !queue.isEmpty()) {

                currentIncident = queue.poll(
                    500,
                    TimeUnit.MILLISECONDS
                );

                if (currentIncident == null) {
                    continue;
                }

                persistWithRetry(currentIncident);

                currentIncident = null;
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            if (currentIncident != null) {

                metrics.recordFailed();

                System.err.println(
                    "Incident persistence interrupted: "
                    + currentIncident.incidentId()
                );
            }

            System.err.println(
                "Incident writer interrupted. "
                + "Remaining queue size: "
                + queue.size()
            );

        } finally {

            System.out.println(
                "Incident database writer stopped"
            );
        }
    }

    private void persistWithRetry(
            MarketIncident incident)
            throws InterruptedException {

        for (int attempt = 1;
                attempt <= MAX_ATTEMPTS;
                attempt++) {

            try {

                boolean inserted =
                    repository.save(incident);

                if (inserted) {

                    metrics.recordSaved();

                    System.out.println(
                        "[INCIDENT SAVED] "
                        + incident.incidentId()
                        + " | Symbol: "
                        + incident.symbol()
                        + " | Events: "
                        + incident.eventCount()
                    );

                } else {

                    metrics.recordDuplicate();

                    System.out.println(
                        "[INCIDENT ALREADY EXISTS] "
                        + incident.incidentId()
                    );
                }

                return;

            } catch (SQLException e) {

                System.err.println(
                    "Incident persistence failed"
                    + " | ID: " + incident.incidentId()
                    + " | Attempt: " + attempt
                    + " | SQLState: " + e.getSQLState()
                    + " | Error: " + e.getMessage()
                );

                if (attempt == MAX_ATTEMPTS
                        || !isRetryable(e)) {

                    metrics.recordFailed();

                    return;
                }

                metrics.recordRetry();

                long backoff =
                    INITIAL_BACKOFF_MS
                    * (1L << (attempt - 1));

                Thread.sleep(backoff);

            } catch (RuntimeException e) {

                metrics.recordFailed();

                System.err.println(
                    "Unexpected incident persistence error"
                    + " | ID: " + incident.incidentId()
                    + " | Error: " + e.getMessage()
                );

                return;
            }
        }
    }

    private boolean isRetryable(SQLException e) {

        String sqlState = e.getSQLState();

        if (sqlState == null) {
            return e instanceof java.sql.SQLTransientException;
        }

        return sqlState.startsWith("08")
            || sqlState.equals("40001")
            || sqlState.equals("40P01")
            || sqlState.equals("57P01")
            || sqlState.equals("57P02")
            || sqlState.equals("57P03");
    }

    public void stop() {

        running = false;
    }
}