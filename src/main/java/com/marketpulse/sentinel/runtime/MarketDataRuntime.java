package com.marketpulse.sentinel.runtime;

import com.marketpulse.sentinel.ingestion.AlpacaWebSocketClient;
import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.MetricsReporter;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;
import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.processing.PartitionedEventQueue;
import com.marketpulse.sentinel.processing.MarketEventConsumer;
import com.marketpulse.sentinel.persistence.DatabaseWriter;
import com.marketpulse.sentinel.persistence.PersistenceQueue;
import com.marketpulse.sentinel.persistence.TradeRepository;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.persistence.IncidentPersistenceQueue;
import com.marketpulse.sentinel.persistence.IncidentDatabaseWriter;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import java.net.http.WebSocket;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import com.marketpulse.sentinel.config.MarketPulseProperties;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.ObjectProvider;

@Component
public class MarketDataRuntime {

    private boolean startedOnce;
    private PartitionedEventQueue processingQueue;
    private PersistenceQueue tradeQueue;
    private WebSocket socket;
    private ExecutorService executor;
    private ExecutorService databaseExecutor;
    private ExecutorService incidentExecutor;
    private ScheduledExecutorService scheduler;
    private DatabaseWriter writer;
    private IncidentDatabaseWriter incidentWriter;
    private volatile boolean running;
    private final MarketPulseProperties properties;
    private final MarketMetrics metrics;
    private final PersistenceMetrics persistenceMetrics;
    private final AnomalyMetrics anomalyMetrics;
    private final IncidentPersistenceMetrics incidentPersistenceMetrics;
    private final AnalyticsRegistry analyticsRegistry;

    private final ObjectProvider<TradeRepository> tradeRepositoryProvider;
    private final ObjectProvider<IncidentRepository> incidentRepositoryProvider;
    private final FeedHealthMonitor healthMonitor;
    private final StaleFeedDetector staleFeedDetector;
    private final AnomalyEngineFactory anomalyEngineFactory;
    private final IncidentRecorder incidentRecorder;
    private final IncidentPersistenceQueue incidentQueue;
    private final IncidentPersistenceHandler incidentHandler;

    public MarketDataRuntime(
            MarketPulseProperties properties,
            MarketMetrics metrics,
            PersistenceMetrics persistenceMetrics,
            AnomalyMetrics anomalyMetrics,
            IncidentPersistenceMetrics incidentPersistenceMetrics,
            AnalyticsRegistry analyticsRegistry,
            ObjectProvider<TradeRepository> tradeRepositoryProvider,
            ObjectProvider<IncidentRepository> incidentRepositoryProvider,
            FeedHealthMonitor healthMonitor,
            StaleFeedDetector staleFeedDetector,
            AnomalyEngineFactory anomalyEngineFactory,
            IncidentRecorder incidentRecorder,
            IncidentPersistenceQueue incidentQueue,
            IncidentPersistenceHandler incidentHandler) {
        this.properties = Objects.requireNonNull(properties);
        this.metrics = Objects.requireNonNull(metrics);
        this.persistenceMetrics = Objects.requireNonNull(persistenceMetrics);
        this.anomalyMetrics = Objects.requireNonNull(anomalyMetrics);
        this.incidentPersistenceMetrics = Objects.requireNonNull(incidentPersistenceMetrics);
        this.analyticsRegistry = Objects.requireNonNull(analyticsRegistry);
        this.tradeRepositoryProvider = Objects.requireNonNull(tradeRepositoryProvider);
        this.incidentRepositoryProvider = Objects.requireNonNull(incidentRepositoryProvider);
        this.healthMonitor = Objects.requireNonNull(healthMonitor);
        this.staleFeedDetector = Objects.requireNonNull(staleFeedDetector);
        this.anomalyEngineFactory = Objects.requireNonNull(anomalyEngineFactory);
        this.incidentRecorder = Objects.requireNonNull(incidentRecorder);
        this.incidentQueue = Objects.requireNonNull(incidentQueue);
        this.incidentHandler = Objects.requireNonNull(incidentHandler);
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        if (startedOnce) {
            throw new IllegalStateException("Runtime restart requires a fresh Spring context");
        }
        startedOnce = true;
        try {
            int partitionCount = properties.processing().partitionCount();
            int capacityPerPartition = properties.processing().queueCapacity();

            PartitionedEventQueue queue = new PartitionedEventQueue(
                    partitionCount,
                    capacityPerPartition);

            this.processingQueue = queue;
            PersistenceQueue persistenceQueue = new PersistenceQueue(
                    properties.persistence().queueCapacity());
            this.tradeQueue = persistenceQueue;
            Set<String> symbols = properties.symbols();
            long reportMillis = properties.monitoring().reportInterval().toMillis();
            long incidentCheckMillis = properties.monitoring().incidentCheckInterval().toMillis();
            analyticsRegistry.clear();

            AlpacaWebSocketClient client = new AlpacaWebSocketClient(
                    queue,
                    metrics,
                    staleFeedDetector,
                    symbols);
            client.setHealthMonitor(healthMonitor);

            TradeRepository repository = tradeRepositoryProvider.getObject();

            this.writer = new DatabaseWriter(
                    persistenceQueue,
                    repository,
                    persistenceMetrics,
                    properties.persistence().batchSize(),
                    properties.persistence().flushInterval().toMillis());
            IncidentRepository incidentRepository = incidentRepositoryProvider.getObject();

            this.incidentWriter = new IncidentDatabaseWriter(
                    incidentQueue,
                    incidentRepository,
                    incidentPersistenceMetrics);

            this.executor = Executors.newFixedThreadPool(
                    partitionCount);

            this.databaseExecutor = Executors.newSingleThreadExecutor();

            this.incidentExecutor = Executors.newSingleThreadExecutor();

            this.scheduler = Executors.newSingleThreadScheduledExecutor();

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
                                anomalyEngineFactory.create(),
                                anomalyMetrics,
                                incidentRecorder,
                                incidentHandler,
                                analyticsRegistry));
            }

            // Connect before starting monitoring timers.
            staleFeedDetector.registerSymbols(symbols);
            socket = client.connect();

            // Incident lifecycle manager

            IncidentLifecycleManager lifecycleManager = new IncidentLifecycleManager(
                    incidentRecorder,
                    incidentHandler);

            scheduler.scheduleAtFixedRate(
                    lifecycleManager,
                    incidentCheckMillis,
                    incidentCheckMillis,
                    TimeUnit.MILLISECONDS);

            // Market processing metrics

            scheduler.scheduleAtFixedRate(
                    new MetricsReporter(metrics, queue),
                    reportMillis,
                    reportMillis,
                    TimeUnit.MILLISECONDS);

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
                                + persistenceMetrics.getFailed());

            }, reportMillis, reportMillis, TimeUnit.MILLISECONDS);

            // Stale feed monitoring
            scheduler.scheduleAtFixedRate(() -> {

                System.out.println(
                        "\n========== INCIDENT PERSISTENCE ==========");

                System.out.println(
                        "Active incidents: "
                                + incidentRecorder.activeIncidentCount());

                System.out.println(
                        "Queue size: "
                                + incidentQueue.size()
                                + "/" + incidentQueue.capacity());

                System.out.println(
                        "Queued: " + incidentPersistenceMetrics.getQueued());

                System.out.println(
                        "Saved: " + incidentPersistenceMetrics.getSaved());

                System.out.println(
                        "Duplicates: " + incidentPersistenceMetrics.getDuplicates());

                System.out.println(
                        "Rejected: " + incidentPersistenceMetrics.getRejected());

                System.out.println(
                        "Failed: " + incidentPersistenceMetrics.getFailed());

                System.out.println(
                        "Retries: " + incidentPersistenceMetrics.getRetries());

                System.out.println(
                        "==========================================\n");

            }, reportMillis, reportMillis, TimeUnit.MILLISECONDS);

            scheduler.scheduleAtFixedRate(() -> {

                try {

                    for (MarketAnomaly anomaly : staleFeedDetector.check()) {

                        anomalyMetrics.record(anomaly);

                        FeedHealth health = healthMonitor.recordObservation(
                                anomaly.symbol(),
                                List.of(anomaly));

                        System.err.println(
                                "[STALE FEED] "
                                        + anomaly.symbol()
                                        + " | Health: " + health
                                        + " | Metadata: "
                                        + anomaly.metadata());
                    }

                } catch (RuntimeException e) {

                    System.err.println(
                            "Stale monitor failed: "
                                    + e.getMessage());
                }

            }, reportMillis, reportMillis, TimeUnit.MILLISECONDS);

            // Anomaly and feed health reporting

            scheduler.scheduleAtFixedRate(() -> {

                System.out.println(
                        "\n========== SENTINEL HEALTH ==========");

                System.out.println(
                        "Total anomalies: "
                                + anomalyMetrics.getTotal());

                System.out.println(
                        "Critical anomalies: "
                                + anomalyMetrics.getCritical());

                for (AnomalyType type : AnomalyType.values()) {

                    System.out.println(
                            type + ": "
                                    + anomalyMetrics.getCount(type));
                }

                for (String symbol : symbols) {

                    System.out.println(
                            symbol + ": "
                                    + healthMonitor.getHealth(symbol));
                }

                System.out.println(
                        "=====================================\n");

            }, reportMillis, reportMillis, TimeUnit.MILLISECONDS);

            running = true;
            System.out.println("[MarketDataRuntime] Financial engine started");
        } catch (RuntimeException e) {
            try {
                stop();
            } catch (RuntimeException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw new IllegalStateException("Failed to start market data runtime", e);
        }
    }

    public boolean isRunning() {
        return running;
    }

    public AnalyticsRegistry getAnalyticsRegistry() {

        return analyticsRegistry;
    }

    public synchronized void stop() {
        running = false;
        if (socket != null) {
            socket.abort();
            socket = null;
        }

        // Stop producers before stopping persistence consumers.
        if (scheduler != null)
            scheduler.shutdownNow();
        if (executor != null)
            executor.shutdownNow();
        boolean schedulerStopped = await(scheduler, 5);
        boolean workersStopped = await(executor, 5);
        if (!schedulerStopped || !workersStopped) {
            throw new IllegalStateException("Market data producers did not terminate");
        }

        if (writer != null)
            writer.stop();
        if (incidentWriter != null)
            incidentWriter.stop();
        if (databaseExecutor != null)
            databaseExecutor.shutdown();
        if (incidentExecutor != null)
            incidentExecutor.shutdown();

        boolean tradesStopped = finishWriter(databaseExecutor);
        boolean incidentsStopped = finishWriter(incidentExecutor);
        if (!tradesStopped || !incidentsStopped) {
            throw new IllegalStateException("Persistence workers did not terminate");
        }

        if (processingQueue != null) {
            for (int i = 0; i < processingQueue.partitionCount(); i++) {
                int remaining = processingQueue.getPartition(i).size();
                if (remaining > 0) {
                    System.err.println("Unprocessed trades in partition " + i + ": " + remaining);
                }
            }
        }
        if (tradeQueue != null && !tradeQueue.isEmpty()) {
            System.err.println("Unpersisted trades: " + tradeQueue.size());
        }
        if (!incidentQueue.isEmpty()) {
            System.err.println("Unpersisted incidents: " + incidentQueue.size());
        }
        if (incidentRecorder.activeIncidentCount() > 0) {
            System.err.println("Incomplete incidents: " + incidentRecorder.activeIncidentCount());
        }
        // Spring owns the shared database pool; do not close it here.
        scheduler = null;
        executor = null;
        databaseExecutor = null;
        incidentExecutor = null;
        writer = null;
        incidentWriter = null;
        System.out.println("[MarketDataRuntime] Financial engine stopped");
    }

    private boolean finishWriter(ExecutorService service) {
        if (await(service, 30))
            return true;
        service.shutdownNow();
        return await(service, 5);
    }

    private boolean await(ExecutorService service, long seconds) {
        if (service == null)
            return true;
        try {
            return service.awaitTermination(seconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
