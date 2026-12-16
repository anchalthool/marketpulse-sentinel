package com.marketpulse.sentinel;

import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.marketpulse.sentinel.ingestion.AlpacaWebSocketClient;
import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.MetricsReporter;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;
import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.processing.PartitionedEventQueue;
import com.marketpulse.sentinel.processing.MarketEventConsumer;
import com.marketpulse.sentinel.persistence.DatabaseConnection;
import com.marketpulse.sentinel.persistence.DatabaseWriter;
import com.marketpulse.sentinel.persistence.PersistenceQueue;
import com.marketpulse.sentinel.persistence.TradeRepository;
import com.marketpulse.sentinel.persistence.PostgresTradeRepository;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.persistence.PostgresIncidentRepository;
import com.marketpulse.sentinel.persistence.IncidentPersistenceQueue;
import com.marketpulse.sentinel.persistence.IncidentDatabaseWriter;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import java.util.function.Consumer;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Set;
import java.util.List;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@SpringBootApplication
public class MarketpulseSentinelApplication {

    public static void main(String[] args)
            throws InterruptedException {

        int partitionCount = 3;
        int capacityPerPartition = 10_000;

        PartitionedEventQueue queue =
            new PartitionedEventQueue(
                partitionCount,
                capacityPerPartition
            );

        MarketMetrics metrics =
            new MarketMetrics();

        PersistenceMetrics persistenceMetrics =
            new PersistenceMetrics();

        PersistenceQueue persistenceQueue =
            new PersistenceQueue(20_000);

        FeedHealthMonitor healthMonitor =
            new FeedHealthMonitor(3, 5);

        AnomalyMetrics anomalyMetrics =
            new AnomalyMetrics();

        StaleFeedDetector staleFeedDetector =
            new StaleFeedDetector(
                Duration.ofSeconds(30)
            );

        // Initialize incident recorder

        IncidentRecorder incidentRecorder =
            new IncidentRecorder(
                Duration.ofSeconds(60),
                Duration.ofSeconds(60),
                50_000,
                100_000
            );
		IncidentPersistenceQueue incidentQueue =
    new IncidentPersistenceQueue(10);

IncidentPersistenceMetrics incidentMetrics =
    new IncidentPersistenceMetrics();
        // Incident completion handler

        Consumer<MarketIncident> incidentHandler = incident -> {

    boolean published = incidentQueue.publish(incident);

    if (published) {

        incidentMetrics.recordQueued();

        System.out.println(
            "[INCIDENT QUEUED]"
            + " | ID: " + incident.incidentId()
            + " | Symbol: " + incident.symbol()
            + " | Trigger: " + incident.trigger().type()
            + " | Status: " + incident.status()
            + " | Events: " + incident.eventCount()
        );

    } else {

        incidentMetrics.recordRejected();

        System.err.println(
            "[INCIDENT QUEUE FULL]"
            + " | ID: " + incident.incidentId()
            + " | Symbol: " + incident.symbol()
            + " | Events: " + incident.eventCount()
        );
    }
};
        Set<String> symbols = Set.of(
            "AAPL",
            "NVDA",
            "MSFT",
            "GS",
            "JPM"
        );

        staleFeedDetector.registerSymbols(symbols);

        AlpacaWebSocketClient client =
            new AlpacaWebSocketClient(
                queue,
                metrics,
                staleFeedDetector
            );

        try (DatabaseConnection database =
                new DatabaseConnection()) {

            TradeRepository repository =
                new PostgresTradeRepository(database);

            DatabaseWriter writer =
                new DatabaseWriter(
                    persistenceQueue,
                    repository,
                    persistenceMetrics,
                    500,
                    1000
                );
				IncidentRepository incidentRepository =
    new PostgresIncidentRepository(database);

IncidentDatabaseWriter incidentWriter =
    new IncidentDatabaseWriter(
        incidentQueue,
        incidentRepository,
        incidentMetrics
    );

            ExecutorService executor =
                Executors.newFixedThreadPool(
                    partitionCount
                );

            ExecutorService databaseExecutor =
                Executors.newSingleThreadExecutor();

            ExecutorService incidentExecutor =
                Executors.newSingleThreadExecutor();

            ScheduledExecutorService scheduler =
                Executors.newSingleThreadScheduledExecutor();

            WebSocket socket = null;

            try {
				
                // Start database writer

                databaseExecutor.submit(writer);
				incidentExecutor.submit(incidentWriter);
                // Start partition consumers

                for (int i = 0; i < partitionCount; i++) {

                    executor.submit(
                        new MarketEventConsumer(
                            queue.getPartition(i),
                            metrics,
                            persistenceQueue,
                            persistenceMetrics,
                            healthMonitor,
                            anomalyMetrics,
                            incidentRecorder,
                            incidentHandler
                        )
                    );
                }

                // Incident lifecycle manager

                IncidentLifecycleManager lifecycleManager =
                    new IncidentLifecycleManager(
                        incidentRecorder,
                        incidentHandler
                    );

                scheduler.scheduleAtFixedRate(
                    lifecycleManager,
                    1,
                    1,
                    TimeUnit.SECONDS
                );

                // Market processing metrics

                scheduler.scheduleAtFixedRate(
                    new MetricsReporter(metrics, queue),
                    5,
                    5,
                    TimeUnit.SECONDS
                );

                // Database persistence metrics

                scheduler.scheduleAtFixedRate(() -> {

                    System.out.println(
                        "DB Queue: "
                            + persistenceQueue.size()

                            + " | Inserted: "
                            + persistenceMetrics.getInserted()

                            + " | Duplicates: "
                            + persistenceMetrics.getDuplicates()

                            + " | Unknown: "
                            + persistenceMetrics.getUnknown()

                            + " | Batches: "
                            + persistenceMetrics.getBatches()

                            + " | Rejected: "
                            + persistenceMetrics.getRejected()

                            + " | Failed: "
                            + persistenceMetrics.getFailed()
                    );

                }, 5, 5, TimeUnit.SECONDS);

                // Stale feed monitoring
				scheduler.scheduleAtFixedRate(() -> {

    System.out.println(
        "\n========== INCIDENT PERSISTENCE =========="
    );

    System.out.println(
        "Active incidents: "
        + incidentRecorder.activeIncidentCount()
    );

    System.out.println(
        "Queue size: "
        + incidentQueue.size()
        + "/" + incidentQueue.capacity()
    );

    System.out.println(
        "Queued: " + incidentMetrics.getQueued()
    );

    System.out.println(
        "Saved: " + incidentMetrics.getSaved()
    );

    System.out.println(
        "Duplicates: " + incidentMetrics.getDuplicates()
    );

    System.out.println(
        "Rejected: " + incidentMetrics.getRejected()
    );

    System.out.println(
        "Failed: " + incidentMetrics.getFailed()
    );

    System.out.println(
        "Retries: " + incidentMetrics.getRetries()
    );

    System.out.println(
        "==========================================\n"
    );

}, 5, 5, TimeUnit.SECONDS);

                scheduler.scheduleAtFixedRate(() -> {

                    try {

                        for (MarketAnomaly anomaly :
                                staleFeedDetector.check()) {

                            anomalyMetrics.record(anomaly);

                            FeedHealth health =
                                healthMonitor.recordObservation(
                                    anomaly.symbol(),
                                    List.of(anomaly)
                                );

                            System.err.println(
                                "[STALE FEED] "
                                    + anomaly.symbol()
                                    + " | Health: " + health
                                    + " | Metadata: "
                                    + anomaly.metadata()
                            );
                        }

                    } catch (RuntimeException e) {

                        System.err.println(
                            "Stale monitor failed: "
                                + e.getMessage()
                        );
                    }

                }, 5, 5, TimeUnit.SECONDS);

                // Anomaly and feed health reporting

                scheduler.scheduleAtFixedRate(() -> {

                    System.out.println(
                        "\n========== SENTINEL HEALTH =========="
                    );

                    System.out.println(
                        "Total anomalies: "
                            + anomalyMetrics.getTotal()
                    );

                    System.out.println(
                        "Critical anomalies: "
                            + anomalyMetrics.getCritical()
                    );

                    for (AnomalyType type :
                            AnomalyType.values()) {

                        System.out.println(
                            type + ": "
                                + anomalyMetrics.getCount(type)
                        );
                    }

                    for (String symbol : symbols) {

                        System.out.println(
                            symbol + ": "
                                + healthMonitor.getHealth(symbol)
                        );
                    }

                    System.out.println(
                        "=====================================\n"
                    );

                }, 5, 5, TimeUnit.SECONDS);

                // Connect to live market data

                socket = client.connect();

                // Keep application running

                new CountDownLatch(1).await();

            } finally {

    if (socket != null) {
        socket.abort();
    }

    scheduler.shutdownNow();

    executor.shutdownNow();

    scheduler.awaitTermination(
        5, TimeUnit.SECONDS
    );

    executor.awaitTermination(
        5, TimeUnit.SECONDS
    );

    writer.stop();

    incidentWriter.stop();

    databaseExecutor.shutdown();

    incidentExecutor.shutdown();

    if (!databaseExecutor.awaitTermination(
            30, TimeUnit.SECONDS)) {

        databaseExecutor.shutdownNow();
    }

    if (!incidentExecutor.awaitTermination(
            30, TimeUnit.SECONDS)) {

        incidentExecutor.shutdownNow();
    }

    System.out.println(
        "Remaining trade queue: "
        + persistenceQueue.size()
    );

    System.out.println(
        "Remaining incident queue: "
        + incidentQueue.size()
    );
}
        }
    }
}