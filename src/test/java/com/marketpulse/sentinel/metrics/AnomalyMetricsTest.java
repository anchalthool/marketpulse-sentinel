package com.marketpulse.sentinel.metrics;

import com.marketpulse.sentinel.anomaly.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class AnomalyMetricsTest {

    private AnomalyMetrics metrics;

    @BeforeEach
    void setUp() {

        metrics = new AnomalyMetrics();
    }

    private MarketAnomaly createAnomaly(
            AnomalyType type,
            AnomalySeverity severity) {

        return new MarketAnomaly(
            UUID.randomUUID(),
            type,
            severity,
            "AAPL",
            Instant.parse("2026-12-15T15:00:00Z"),
            "Synthetic test anomaly",
            Map.of()
        );
    }

    @Test
    void shouldInitializeAllCountersToZero() {

        assertEquals(0, metrics.getTotal());

        assertEquals(0, metrics.getCritical());

        for (AnomalyType type : AnomalyType.values()) {

            assertEquals(
                0,
                metrics.getCount(type)
            );
        }
    }

    @Test
    void shouldRecordWarningAnomaly() {

        metrics.record(
            createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING
            )
        );

        assertEquals(1, metrics.getTotal());

        assertEquals(0, metrics.getCritical());

        assertEquals(
            1,
            metrics.getCount(AnomalyType.HIGH_LATENCY)
        );
    }

    @Test
    void shouldRecordCriticalAnomaly() {

        metrics.record(
            createAnomaly(
                AnomalyType.PRICE_SPIKE,
                AnomalySeverity.CRITICAL
            )
        );

        assertEquals(1, metrics.getTotal());

        assertEquals(1, metrics.getCritical());

        assertEquals(
            1,
            metrics.getCount(AnomalyType.PRICE_SPIKE)
        );
    }

    @Test
    void shouldMaintainIndependentTypeCounters() {

        metrics.record(
            createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING
            )
        );

        metrics.record(
            createAnomaly(
                AnomalyType.DUPLICATE_TRADE,
                AnomalySeverity.WARNING
            )
        );

        assertEquals(2, metrics.getTotal());

        assertEquals(
            1,
            metrics.getCount(AnomalyType.HIGH_LATENCY)
        );

        assertEquals(
            1,
            metrics.getCount(AnomalyType.DUPLICATE_TRADE)
        );

        assertEquals(
            0,
            metrics.getCount(AnomalyType.PRICE_SPIKE)
        );
    }

    @Test
    void shouldCountEveryAnomalyType() {

        for (AnomalyType type : AnomalyType.values()) {

            metrics.record(
                createAnomaly(
                    type,
                    AnomalySeverity.WARNING
                )
            );
        }

        assertEquals(
            AnomalyType.values().length,
            metrics.getTotal()
        );

        for (AnomalyType type : AnomalyType.values()) {

            assertEquals(
                1,
                metrics.getCount(type)
            );
        }
    }

    @Test
    void shouldNotCountInfoAsCritical() {

        metrics.record(
            createAnomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.INFO
            )
        );

        assertEquals(1, metrics.getTotal());

        assertEquals(0, metrics.getCritical());
    }

    @Test
    void shouldHandleConcurrentUpdates()
            throws Exception {

        int threadCount = 10;

        int updatesPerThread = 10_000;

        ExecutorService executor =
            Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready =
            new CountDownLatch(threadCount);

        CountDownLatch start =
            new CountDownLatch(1);

        List<Future<?>> futures =
            new ArrayList<>();

        MarketAnomaly anomaly = createAnomaly(
            AnomalyType.HIGH_LATENCY,
            AnomalySeverity.CRITICAL
        );

        try {

            for (int i = 0; i < threadCount; i++) {

                futures.add(
                    executor.submit(() -> {

                        ready.countDown();

                        start.await();

                        for (
                            int j = 0;
                            j < updatesPerThread;
                            j++
                        ) {

                            metrics.record(anomaly);
                        }

                        return null;
                    })
                );
            }

            assertTrue(
                ready.await(5, TimeUnit.SECONDS)
            );

            start.countDown();

            for (Future<?> future : futures) {

                future.get(15, TimeUnit.SECONDS);
            }

            long expected =
                (long) threadCount * updatesPerThread;

            assertEquals(
                expected,
                metrics.getTotal()
            );

            assertEquals(
                expected,
                metrics.getCritical()
            );

            assertEquals(
                expected,
                metrics.getCount(
                    AnomalyType.HIGH_LATENCY
                )
            );

        } finally {

            start.countDown();

            executor.shutdownNow();

            executor.awaitTermination(
                5,
                TimeUnit.SECONDS
            );
        }
    }
}