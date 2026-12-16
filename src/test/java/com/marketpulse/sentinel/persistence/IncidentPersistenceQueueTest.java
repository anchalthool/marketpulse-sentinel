package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.anomaly.*;

import org.junit.jupiter.api.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class IncidentPersistenceQueueTest {

    private IncidentPersistenceQueue queue;

    @BeforeEach
    void setup() {

        queue = new IncidentPersistenceQueue(10);
    }

    private MarketIncident createIncident() {

        Instant now = Instant.now();

        MarketAnomaly anomaly = new MarketAnomaly(
            UUID.randomUUID(),
            AnomalyType.HIGH_LATENCY,
            AnomalySeverity.CRITICAL,
            "AAPL",
            now,
            "Synthetic queue test",
            Map.of()
        );

        return new MarketIncident(
            UUID.randomUUID(),
            "AAPL",
            anomaly,
            IncidentStatus.COMPLETED,
            now.minusSeconds(60),
            now.plusSeconds(60),
            List.of()
        );
    }

    @Test
    void shouldPublishAndRetrieveIncident()
            throws InterruptedException {

        MarketIncident incident = createIncident();

        assertTrue(queue.publish(incident));

        assertEquals(1, queue.size());

        MarketIncident retrieved =
            queue.poll(100, TimeUnit.MILLISECONDS);

        assertEquals(incident, retrieved);

        assertTrue(queue.isEmpty());
    }

    @Test
    void shouldPreserveFifoOrdering()
            throws InterruptedException {

        MarketIncident first = createIncident();

        MarketIncident second = createIncident();

        MarketIncident third = createIncident();

        queue.publish(first);
        queue.publish(second);
        queue.publish(third);

        assertEquals(
            first,
            queue.poll(100, TimeUnit.MILLISECONDS)
        );

        assertEquals(
            second,
            queue.poll(100, TimeUnit.MILLISECONDS)
        );

        assertEquals(
            third,
            queue.poll(100, TimeUnit.MILLISECONDS)
        );
    }

    @Test
    void shouldRejectIncidentWhenQueueIsFull() {

        for (int i = 0; i < 10; i++) {

            assertTrue(
                queue.publish(createIncident())
            );
        }

        assertFalse(
            queue.publish(createIncident())
        );

        assertEquals(10, queue.size());

        assertEquals(0, queue.remainingCapacity());
    }

    @Test
    void shouldRecoverCapacityAfterConsumption()
            throws InterruptedException {

        for (int i = 0; i < 10; i++) {

            queue.publish(createIncident());
        }

        assertEquals(0, queue.remainingCapacity());

        queue.poll(100, TimeUnit.MILLISECONDS);

        assertEquals(1, queue.remainingCapacity());

        assertTrue(
            queue.publish(createIncident())
        );

        assertEquals(10, queue.size());
    }

    @Test
    void shouldReturnNullWhenPollTimesOut()
            throws InterruptedException {

        MarketIncident result =
            queue.poll(100, TimeUnit.MILLISECONDS);

        assertNull(result);
    }

    @Test
    void shouldReportCorrectCapacity() {

        assertEquals(10, queue.capacity());

        assertEquals(10, queue.remainingCapacity());

        queue.publish(createIncident());

        queue.publish(createIncident());

        assertEquals(2, queue.size());

        assertEquals(8, queue.remainingCapacity());
    }

    @Test
    void shouldRejectInvalidCapacity() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new IncidentPersistenceQueue(0)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new IncidentPersistenceQueue(-1)
        );
    }

    @Test
    void shouldRejectNullIncident() {

        assertThrows(
            NullPointerException.class,
            () -> queue.publish(null)
        );
    }

    @Test
    void shouldHandleConcurrentProducers()
            throws Exception {

        int producerCount = 10;

        int incidentsPerProducer = 100;

        int total =
            producerCount * incidentsPerProducer;

        IncidentPersistenceQueue largeQueue =
            new IncidentPersistenceQueue(total);

        ExecutorService executor =
            Executors.newFixedThreadPool(producerCount);

        CountDownLatch start =
            new CountDownLatch(1);

        List<Future<?>> futures = new ArrayList<>();

        try {

            for (int i = 0; i < producerCount; i++) {

                futures.add(
                    executor.submit(() -> {

                        start.await();

                        for (int j = 0;
                                j < incidentsPerProducer;
                                j++) {

                            assertTrue(
                                largeQueue.publish(
                                    createIncident()
                                )
                            );
                        }

                        return null;
                    })
                );
            }

            start.countDown();

            for (Future<?> future : futures) {

                future.get(10, TimeUnit.SECONDS);
            }

            assertEquals(total, largeQueue.size());

            Set<UUID> uniqueIds = new HashSet<>();

            for (int i = 0; i < total; i++) {

                MarketIncident incident =
                    largeQueue.poll(
                        100, TimeUnit.MILLISECONDS
                    );

                assertNotNull(incident);

                assertTrue(
                    uniqueIds.add(incident.incidentId())
                );
            }

            assertEquals(total, uniqueIds.size());

            assertTrue(largeQueue.isEmpty());

        } finally {

            executor.shutdownNow();
        }
    }

    @Test
    void shouldEnforceCapacityUnderConcurrency()
            throws Exception {

        int threadCount = 20;

        ExecutorService executor =
            Executors.newFixedThreadPool(threadCount);

        CountDownLatch start =
            new CountDownLatch(1);

        AtomicInteger accepted = new AtomicInteger();

        AtomicInteger rejected = new AtomicInteger();

        List<Future<?>> futures = new ArrayList<>();

        try {

            for (int i = 0; i < threadCount; i++) {

                futures.add(
                    executor.submit(() -> {

                        start.await();

                        if (queue.publish(createIncident())) {

                            accepted.incrementAndGet();

                        } else {

                            rejected.incrementAndGet();
                        }

                        return null;
                    })
                );
            }

            start.countDown();

            for (Future<?> future : futures) {

                future.get(10, TimeUnit.SECONDS);
            }

            assertEquals(10, accepted.get());

            assertEquals(10, rejected.get());

            assertEquals(10, queue.size());

        } finally {

            executor.shutdownNow();
        }
    }

    @Test
    void shouldHandleConcurrentConsumers()
            throws Exception {

        int total = 1000;

        int consumerCount = 5;

        IncidentPersistenceQueue largeQueue =
            new IncidentPersistenceQueue(total);

        Set<UUID> expectedIds = new HashSet<>();

        for (int i = 0; i < total; i++) {

            MarketIncident incident = createIncident();

            expectedIds.add(incident.incidentId());

            assertTrue(largeQueue.publish(incident));
        }

        Set<UUID> consumedIds =
            ConcurrentHashMap.newKeySet();

        ExecutorService executor =
            Executors.newFixedThreadPool(consumerCount);

        List<Future<?>> futures = new ArrayList<>();

        try {

            for (int i = 0; i < consumerCount; i++) {

                futures.add(
                    executor.submit(() -> {

                        for (int j = 0;
                                j < total / consumerCount;
                                j++) {

                            MarketIncident incident =
                                largeQueue.poll(
                                    1, TimeUnit.SECONDS
                                );

                            assertNotNull(incident);

                            assertTrue(
                                consumedIds.add(
                                    incident.incidentId()
                                )
                            );
                        }

                        return null;
                    })
                );
            }

            for (Future<?> future : futures) {

                future.get(10, TimeUnit.SECONDS);
            }

            assertEquals(expectedIds, consumedIds);

            assertTrue(largeQueue.isEmpty());

        } finally {

            executor.shutdownNow();
        }
    }

    @Test
    void shouldInterruptWaitingConsumer()
            throws Exception {

        CountDownLatch started =
            new CountDownLatch(1);

        CompletableFuture<Boolean> interrupted =
            new CompletableFuture<>();

        Thread consumer = new Thread(() -> {

            started.countDown();

            try {

                queue.poll(30, TimeUnit.SECONDS);

                interrupted.complete(false);

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                interrupted.complete(true);
            }
        });

        try {

            consumer.start();

            assertTrue(
                started.await(5, TimeUnit.SECONDS)
            );

            consumer.interrupt();

            assertTrue(
                interrupted.get(5, TimeUnit.SECONDS)
            );

        } finally {

            consumer.interrupt();

            consumer.join(5000);
        }
    }
}