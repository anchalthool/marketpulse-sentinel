package com.marketpulse.sentinel.processing;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.metrics.*;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.persistence.PersistenceQueue;
import com.marketpulse.sentinel.incident.IncidentRecorder;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class PipelineFaultInjectionTest {

    private PartitionedEventQueue queue;

    private PersistenceQueue persistenceQueue;

    private MarketMetrics metrics;

    private PersistenceMetrics persistenceMetrics;

    private AnomalyMetrics anomalyMetrics;

    private FeedHealthMonitor healthMonitor;

    private ExecutorService executor;

    private static final Instant BASE_TIME = Instant.parse("2026-12-15T15:00:00Z");

    @BeforeEach
    void setUp() {

        queue = new PartitionedEventQueue(3, 100);

        persistenceQueue = new PersistenceQueue(100);

        metrics = new MarketMetrics();

        persistenceMetrics = new PersistenceMetrics();

        anomalyMetrics = new AnomalyMetrics();
        IncidentRecorder incidentRecorder = new IncidentRecorder(
                Duration.ofSeconds(60),
                Duration.ofSeconds(60),
                100,
                200);

        healthMonitor = new FeedHealthMonitor(3, 5);

        executor = Executors.newFixedThreadPool(3);

        for (int i = 0; i < 3; i++) {

            executor.submit(
                    new MarketEventConsumer(
                            queue.getPartition(i),
                            metrics,
                            persistenceQueue,
                            persistenceMetrics,
                            healthMonitor,
                            anomalyMetrics,
                            incidentRecorder,
                            incident -> {
                            }));
        }
    }

    @AfterEach
    void tearDown() throws InterruptedException {

        executor.shutdownNow();

        assertTrue(
                executor.awaitTermination(
                        5,
                        TimeUnit.SECONDS));
    }

    private MarketEvent createEvent(
            String symbol,
            String tradeId,
            long eventOffsetMillis,
            long delayMillis) {

        Instant eventTime = BASE_TIME.plusMillis(eventOffsetMillis);

        return new MarketEvent(
                "V",
                symbol,
                tradeId,
                new BigDecimal("250.50"),
                new BigDecimal("100"),
                eventTime,
                eventTime.plusMillis(delayMillis));
    }

    private void publish(MarketEvent event) {

        metrics.recordReceived();

        if (queue.publish(event)) {

            metrics.recordPublished();

        } else {

            metrics.recordRejected();
        }
    }

    private void awaitProcessed(long expected)
            throws InterruptedException {

        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(5);

        while (metrics.getProcessed() < expected) {

            if (System.nanoTime() - deadline >= 0) {

                fail(
                        "Processing timeout. Expected: "
                                + expected
                                + ", Actual: "
                                + metrics.getProcessed());
            }

            Thread.sleep(10);
        }

        assertEquals(
                expected,
                metrics.getProcessed());

        assertEquals(0, metrics.getFailed());
    }

    @Test
    void shouldProcessNormalMarketEvents()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 0, 50));

        publish(createEvent("NVDA", "102", 0, 50));

        publish(createEvent("GS", "103", 0, 50));

        awaitProcessed(3);

        assertEquals(0, anomalyMetrics.getTotal());

        assertEquals(3, persistenceQueue.size());

        assertEquals(3, metrics.getPublished());
    }

    @Test
    void shouldDetectInjectedLatency()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 0, 750));

        awaitProcessed(1);

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.HIGH_LATENCY));

        assertEquals(
                FeedHealth.DEGRADED,
                healthMonitor.getHealth("AAPL"));
    }

    @Test
    void shouldDetectInjectedCriticalLatency()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 0, 2500));

        awaitProcessed(1);

        assertEquals(1, anomalyMetrics.getCritical());

        assertEquals(
                FeedHealth.CRITICAL,
                healthMonitor.getHealth("AAPL"));
    }

    @Test
    void shouldDetectInjectedDuplicate()
            throws InterruptedException {

        MarketEvent event = createEvent("AAPL", "101", 0, 50);

        publish(event);

        publish(event);

        awaitProcessed(2);

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.DUPLICATE_TRADE));

        // Both events are forwarded to persistence.
        // PostgreSQL handles persistent deduplication.

        assertEquals(2, persistenceQueue.size());
    }

    @Test
    void shouldDetectInjectedOutOfOrderEvent()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 1000, 50));

        publish(createEvent("AAPL", "102", 500, 50));

        awaitProcessed(2);

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.OUT_OF_ORDER_EVENT));
    }

    @Test
    void shouldDetectInjectedClockSkew()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 0, -500));

        awaitProcessed(1);

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.CLOCK_SKEW));
    }

    @Test
    void shouldRecoverAfterInjectedFailure()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 0, 2500));

        awaitProcessed(1);

        assertEquals(
                FeedHealth.CRITICAL,
                healthMonitor.getHealth("AAPL"));

        for (int i = 1; i <= 5; i++) {

            publish(
                    createEvent(
                            "AAPL",
                            String.valueOf(101 + i),
                            i * 100,
                            50));
        }

        awaitProcessed(6);

        assertEquals(
                FeedHealth.HEALTHY,
                healthMonitor.getHealth("AAPL"));
    }

    @Test
    void shouldIsolateFailuresBetweenStocks()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 0, 2500));

        publish(createEvent("NVDA", "102", 0, 50));

        publish(createEvent("GS", "103", 0, 50));

        awaitProcessed(3);

        assertEquals(
                FeedHealth.CRITICAL,
                healthMonitor.getHealth("AAPL"));

        assertEquals(
                FeedHealth.HEALTHY,
                healthMonitor.getHealth("NVDA"));

        assertEquals(
                FeedHealth.HEALTHY,
                healthMonitor.getHealth("GS"));
    }

    @Test
    void shouldRejectEventsWhenQueueIsFull() {

        // No consumer is attached to this queue.

        PartitionedEventQueue smallQueue = new PartitionedEventQueue(1, 2);

        assertTrue(
                smallQueue.publish(
                        createEvent("AAPL", "101", 0, 50)));

        assertTrue(
                smallQueue.publish(
                        createEvent("AAPL", "102", 100, 50)));

        assertFalse(
                smallQueue.publish(
                        createEvent("AAPL", "103", 200, 50)));

        assertEquals(
                2,
                smallQueue.getPartition(0).size());
    }

    @Test
    void shouldProcessMultipleFaultTypes()
            throws InterruptedException {

        publish(createEvent("AAPL", "101", 1000, 2500));

        publish(createEvent("AAPL", "101", 1000, 2500));

        publish(createEvent("AAPL", "102", 500, 50));

        publish(createEvent("NVDA", "103", 0, -500));

        awaitProcessed(4);

        assertEquals(4, anomalyMetrics.getTotal());

        assertEquals(1, anomalyMetrics.getCritical());

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.HIGH_LATENCY));

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.DUPLICATE_TRADE));

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.OUT_OF_ORDER_EVENT));

        assertEquals(
                1,
                anomalyMetrics.getCount(
                        AnomalyType.CLOCK_SKEW));

        assertEquals(4, persistenceQueue.size());
    }
}