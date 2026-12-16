package com.marketpulse.sentinel.processing;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.analytics.AnalyticsEngine;
import com.marketpulse.sentinel.analytics.StockAnalytics;
import com.marketpulse.sentinel.persistence.PersistenceQueue;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;
import com.marketpulse.sentinel.anomaly.AnomalyDetectionEngine;
import com.marketpulse.sentinel.anomaly.DetectionResult;
import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;
import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.incident.IncidentRecorder;
import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.analytics.AnalyticsSnapshot;

import java.time.Instant;
import java.util.function.Consumer;

public class MarketEventConsumer implements Runnable {

    private final MarketEventQueue queue;
    private final MarketMetrics metrics;
    private final AnalyticsEngine analyticsEngine = new AnalyticsEngine();
    private final PersistenceQueue persistenceQueue;
    private final PersistenceMetrics persistenceMetrics;
    private final AnomalyDetectionEngine anomalyEngine;
    private final AnalyticsRegistry analyticsRegistry;
    private final AnomalyMetrics anomalyMetrics;
    private final IncidentRecorder incidentRecorder;

    private final Consumer<MarketIncident> completedIncidentHandler;

    // Primary constructor
    public MarketEventConsumer(
            MarketEventQueue queue,
            MarketMetrics metrics,
            PersistenceQueue persistenceQueue,
            PersistenceMetrics persistenceMetrics,
            AnomalyDetectionEngine anomalyEngine,
            AnomalyMetrics anomalyMetrics,
            IncidentRecorder incidentRecorder,
            Consumer<MarketIncident> completedIncidentHandler,
            AnalyticsRegistry analyticsRegistry) {

        this.queue = queue;
        this.metrics = metrics;
        this.persistenceQueue = persistenceQueue;
        this.persistenceMetrics = persistenceMetrics;

        this.anomalyEngine = java.util.Objects.requireNonNull(anomalyEngine);

        this.anomalyMetrics = anomalyMetrics;
        this.incidentRecorder = incidentRecorder;
        this.completedIncidentHandler = completedIncidentHandler;

        this.analyticsRegistry = java.util.Objects.requireNonNull(analyticsRegistry);
    }

    // Compatibility constructor for existing runtime
    public MarketEventConsumer(
            MarketEventQueue queue,
            MarketMetrics metrics,
            PersistenceQueue persistenceQueue,
            PersistenceMetrics persistenceMetrics,
            FeedHealthMonitor healthMonitor,
            AnomalyMetrics anomalyMetrics,
            IncidentRecorder incidentRecorder,
            Consumer<MarketIncident> completedIncidentHandler,
            AnalyticsRegistry analyticsRegistry) {

        this(
                queue,
                metrics,
                persistenceQueue,
                persistenceMetrics,
                new AnomalyDetectionEngine(healthMonitor),
                anomalyMetrics,
                incidentRecorder,
                completedIncidentHandler,
                analyticsRegistry);
    }

    // Compatibility constructor for existing tests
    public MarketEventConsumer(
            MarketEventQueue queue,
            MarketMetrics metrics,
            PersistenceQueue persistenceQueue,
            PersistenceMetrics persistenceMetrics,
            FeedHealthMonitor healthMonitor,
            AnomalyMetrics anomalyMetrics,
            IncidentRecorder incidentRecorder,
            Consumer<MarketIncident> completedIncidentHandler) {

        this(
                queue,
                metrics,
                persistenceQueue,
                persistenceMetrics,
                healthMonitor,
                anomalyMetrics,
                incidentRecorder,
                completedIncidentHandler,
                new AnalyticsRegistry());
    }

    @Override
    public void run() {

        while (!Thread.currentThread().isInterrupted()) {

            try {

                MarketEvent event = queue.consume();

                DetectionResult result = anomalyEngine.detect(event);
                for (MarketIncident incident : incidentRecorder.capture(
                        event,
                        result,
                        Instant.now())) {

                    try {

                        completedIncidentHandler.accept(incident);

                    } catch (RuntimeException e) {

                        System.err.println(
                                "Incident handling failed: "
                                        + incident.incidentId()
                                        + " | "
                                        + e.getMessage());
                    }
                }
                for (MarketAnomaly anomaly : result.anomalies()) {

                    anomalyMetrics.record(anomaly);

                    System.err.println(
                            "[ANOMALY] "
                                    + anomaly.type()
                                    + " | Symbol: " + anomaly.symbol()
                                    + " | Severity: " + anomaly.severity()
                                    + " | Health: " + result.health()
                                    + " | Metadata: " + anomaly.metadata());
                }

                if (!persistenceQueue.publish(event)) {

                    persistenceMetrics.recordRejected();

                    System.err.println(
                            "Persistence queue full: "
                                    + event.tradeId());
                }

                if (!result.isDuplicate()) {

                    process(event);
                }

                metrics.recordProcessed();

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                break;

            } catch (RuntimeException e) {

                metrics.recordFailed();

                System.err.println(
                        "Processing failed: " + e.getMessage());
            }
        }
    }

    private void process(MarketEvent event) {

        StockAnalytics analytics = analyticsEngine.process(event);
        AnalyticsSnapshot snapshot = analytics.createSnapshot(event);

        analyticsRegistry.publish(snapshot);

        System.out.println(
                Thread.currentThread().getName()
                        + " | " + event.symbol()
                        + " | Price: " + analytics.getLastPrice()
                        + " | Trades: " + analytics.getTradeCount()
                        + " | SMA20: " + analytics.getSma20()
                        + " | SMA50: " + analytics.getSma50()
                        + " | SMA200: " + analytics.getSma200()
                        + " | VWAP: " + analytics.getVwap()
                        + " | Volume: " + analytics.getTotalVolume()
                        + " | Volatility: " + analytics.getVolatility()
                        + " | Rolling High: " + analytics.getRollingHigh()
                        + " | Rolling Low: " + analytics.getRollingLow()
                        + " | Range: " + analytics.getPriceRange());
    }

}
