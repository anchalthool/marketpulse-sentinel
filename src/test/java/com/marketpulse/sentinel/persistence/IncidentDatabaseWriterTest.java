package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import org.junit.jupiter.api.*;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IncidentDatabaseWriterTest {

    private IncidentPersistenceQueue queue;

    private IncidentRepository repository;

    private IncidentPersistenceMetrics metrics;

    private IncidentDatabaseWriter writer;

    private ExecutorService executor;

    private Future<?> worker;

    @BeforeEach
    void setup() {

        queue = new IncidentPersistenceQueue(10);

        repository = mock(IncidentRepository.class);

        metrics = new IncidentPersistenceMetrics();

        writer = new IncidentDatabaseWriter(
            queue,
            repository,
            metrics
        );

        executor = Executors.newSingleThreadExecutor();
    }

    @AfterEach
    void cleanup() throws InterruptedException {

        writer.stop();

        executor.shutdown();

        if (!executor.awaitTermination(
                10, TimeUnit.SECONDS)) {

            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(
                    5, TimeUnit.SECONDS
                )
            );
        }
    }

    private MarketIncident createIncident() {

        Instant now = Instant.now();

        MarketAnomaly anomaly = new MarketAnomaly(
            UUID.randomUUID(),
            AnomalyType.HIGH_LATENCY,
            AnomalySeverity.CRITICAL,
            "AAPL",
            now,
            "Synthetic writer test",
            Map.of(
                "observedDelayMillis", "2500"
            )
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

    private void startWriter() {

        worker = executor.submit(writer);
    }

    private void publish(MarketIncident incident) {

        assertTrue(queue.publish(incident));

        metrics.recordQueued();
    }

    private void awaitCondition(
            BooleanSupplier condition)
            throws Exception {

        long deadline =
            System.nanoTime()
            + TimeUnit.SECONDS.toNanos(10);

        while (!condition.getAsBoolean()) {

            if (worker != null && worker.isDone()) {

                worker.get();

                fail("Writer stopped unexpectedly");
            }

            if (System.nanoTime() >= deadline) {

                fail("Condition not satisfied before timeout");
            }

            Thread.sleep(10);
        }
    }

    @Test
    void shouldPersistIncidentSuccessfully()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenReturn(true);

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getSaved() == 1
        );

        assertEquals(1, metrics.getQueued());

        assertEquals(0, metrics.getFailed());

        assertEquals(0, metrics.getRetries());

        verify(repository, times(1))
            .save(incident);
    }

    @Test
    void shouldHandleAlreadyPersistedIncident()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenReturn(false);

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getDuplicates() == 1
        );

        assertEquals(0, metrics.getSaved());

        assertEquals(0, metrics.getFailed());

        assertEquals(0, metrics.getRetries());

        verify(repository, times(1))
            .save(incident);
    }

    @Test
    void shouldRetryTransientConnectionFailure()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new SQLException(
                    "Connection lost",
                    "08006"
                )
            )
            .thenReturn(true);

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getSaved() == 1
        );

        assertEquals(1, metrics.getRetries());

        assertEquals(0, metrics.getFailed());

        verify(repository, times(2))
            .save(incident);
    }

    @Test
    void shouldRetrySerializationFailure()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new SQLException(
                    "Serialization failure",
                    "40001"
                )
            )
            .thenReturn(true);

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getSaved() == 1
        );

        assertEquals(1, metrics.getRetries());

        verify(repository, times(2))
            .save(incident);
    }

    @Test
    void shouldRetryDeadlock()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new SQLException(
                    "Deadlock detected",
                    "40P01"
                )
            )
            .thenReturn(true);

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getSaved() == 1
        );

        assertEquals(1, metrics.getRetries());

        verify(repository, times(2))
            .save(incident);
    }

    @Test
    void shouldNotRetryPermanentFailure()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new SQLException(
                    "Table does not exist",
                    "42P01"
                )
            );

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getFailed() == 1
        );

        assertEquals(0, metrics.getRetries());

        assertEquals(0, metrics.getSaved());

        verify(repository, times(1))
            .save(incident);
    }

    @Test
    void shouldStopAfterRetryExhaustion()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new SQLException(
                    "Database unavailable",
                    "08006"
                )
            );

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getFailed() == 1
        );

        assertEquals(3, metrics.getRetries());

        assertEquals(0, metrics.getSaved());

        verify(repository, times(4))
            .save(incident);
    }

    @Test
    void shouldHandleUnexpectedRuntimeException()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new IllegalStateException(
                    "Unexpected error"
                )
            );

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getFailed() == 1
        );

        assertEquals(0, metrics.getRetries());

        verify(repository, times(1))
            .save(incident);
    }

    @Test
    void shouldContinueAfterFailedIncident()
            throws Exception {

        MarketIncident first = createIncident();

        MarketIncident second = createIncident();

        when(repository.save(first))
            .thenThrow(
                new SQLException(
                    "Invalid data",
                    "22001"
                )
            );

        when(repository.save(second))
            .thenReturn(true);

        publish(first);

        publish(second);

        startWriter();

        awaitCondition(
            () -> metrics.getSaved() == 1
                && metrics.getFailed() == 1
        );

        assertEquals(2, metrics.getQueued());

        assertEquals(0, metrics.getRetries());

        verify(repository).save(first);

        verify(repository).save(second);
    }

    @Test
    void shouldDrainQueueBeforeStopping()
            throws Exception {

        when(repository.save(any(MarketIncident.class)))
            .thenReturn(true);

        for (int i = 0; i < 5; i++) {

            publish(createIncident());
        }

        writer.stop();

        startWriter();

        worker.get(10, TimeUnit.SECONDS);

        assertTrue(queue.isEmpty());

        assertEquals(5, metrics.getSaved());

        assertEquals(0, metrics.getFailed());

        verify(repository, times(5))
            .save(any(MarketIncident.class));
    }

    @Test
    void shouldHandleUncertainCommitThroughIdempotency()
            throws Exception {

        MarketIncident incident = createIncident();

        when(repository.save(incident))
            .thenThrow(
                new SQLException(
                    "Connection lost after possible commit",
                    "08006"
                )
            )
            .thenReturn(false);

        publish(incident);

        startWriter();

        awaitCondition(
            () -> metrics.getDuplicates() == 1
        );

        assertEquals(1, metrics.getRetries());

        assertEquals(0, metrics.getFailed());

        verify(repository, times(2))
            .save(incident);
    }
}