package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class PostgresIncidentRepositoryIT {

    private static DatabaseConnection database;

    private IncidentRepository repository;

    private static final Instant BASE_TIME =
        Instant.parse("2026-12-15T15:00:00Z");

    @BeforeAll
    static void setupDatabase() throws SQLException {

        database = new DatabaseConnection(
            "jdbc:postgresql://localhost:5432/marketpulse_test",
            System.getenv("DB_USER"),
            System.getenv("DB_PASSWORD")
        );

        try (
            Connection connection =
                database.getConnection();

            Statement statement =
                connection.createStatement();

            ResultSet result =
                statement.executeQuery(
                    "SELECT current_database()"
                )
        ) {

            assertTrue(result.next());

            assertEquals(
                "marketpulse_test",
                result.getString(1)
            );
        }
    }

    @BeforeEach
    void setup() throws SQLException {

        repository =
            new PostgresIncidentRepository(database);

        try (
            Connection connection =
                database.getConnection();

            Statement statement =
                connection.createStatement()
        ) {

            statement.executeUpdate(
                "DELETE FROM market_incidents"
            );
        }
    }

    @AfterAll
    static void cleanup() {

        if (database != null) {
            database.close();
        }
    }

    private MarketEvent createEvent(String symbol) {

        return new MarketEvent(
            "TEST",
            symbol,
            UUID.randomUUID().toString(),
            new BigDecimal("250.123456789"),
            new BigDecimal("100"),
            BASE_TIME,
            BASE_TIME.plusMillis(2500)
        );
    }

    private MarketIncident createIncident(
            String symbol,
            AnomalyType type,
            List<RecordedEvent> events) {

        MarketAnomaly anomaly = new MarketAnomaly(
            UUID.randomUUID(),
            type,
            AnomalySeverity.CRITICAL,
            symbol,
            BASE_TIME,
            "Synthetic integration test",
            Map.of(
                "observedDelayMillis", "2500",
                "source", "TEST"
            )
        );

        return new MarketIncident(
            UUID.randomUUID(),
            symbol,
            anomaly,
            IncidentStatus.COMPLETED,
            BASE_TIME.minusSeconds(60),
            BASE_TIME.plusSeconds(60),
            events
        );
    }

    private MarketIncident createIncident(
            String symbol) {

        MarketEvent event = createEvent(symbol);

        return createIncident(
            symbol,
            AnomalyType.HIGH_LATENCY,
            List.of(
                new RecordedEvent(
                    1,
                    event,
                    BASE_TIME.plusSeconds(3)
                )
            )
        );
    }

    @Test
    void shouldSaveAndRetrieveIncident()
            throws SQLException {

        MarketIncident incident =
            createIncident("AAPL");

        assertTrue(repository.save(incident));

        MarketIncident retrieved =
            repository.findById(
                incident.incidentId()
            ).orElseThrow();

        assertEquals(incident, retrieved);

        assertEquals(1, repository.count());
    }

    @Test
    void shouldPreventDuplicateIncident()
            throws SQLException {

        MarketIncident incident =
            createIncident("AAPL");

        assertTrue(repository.save(incident));

        assertFalse(repository.save(incident));

        assertEquals(1, repository.count());
    }

    @Test
    void shouldPreserveDuplicateTrades()
            throws SQLException {

        MarketEvent event = createEvent("AAPL");

        MarketIncident incident = createIncident(
            "AAPL",
            AnomalyType.DUPLICATE_TRADE,
            List.of(
                new RecordedEvent(
                    1, event, BASE_TIME
                ),
                new RecordedEvent(
                    2, event,
                    BASE_TIME.plusMillis(100)
                )
            )
        );

        repository.save(incident);

        MarketIncident retrieved =
            repository.findById(
                incident.incidentId()
            ).orElseThrow();

        assertEquals(2, retrieved.eventCount());

        assertEquals(
            retrieved.events().get(0).event().tradeId(),
            retrieved.events().get(1).event().tradeId()
        );

        assertNotEquals(
            retrieved.events().get(0).sequence(),
            retrieved.events().get(1).sequence()
        );
    }

    @Test
    void shouldPreserveFinancialPrecision()
            throws SQLException {

        MarketIncident incident =
            createIncident("NVDA");

        repository.save(incident);

        MarketIncident retrieved =
            repository.findById(
                incident.incidentId()
            ).orElseThrow();

        BigDecimal expected =
            new BigDecimal("250.123456789");

        BigDecimal actual =
            retrieved.events()
                .getFirst()
                .event()
                .price();

        assertEquals(
            0,
            expected.compareTo(actual)
        );
    }

    @Test
    void shouldPreserveAnomalyMetadata()
            throws SQLException {

        MarketIncident incident =
            createIncident("MSFT");

        repository.save(incident);

        MarketIncident retrieved =
            repository.findById(
                incident.incidentId()
            ).orElseThrow();

        assertEquals(
            incident.trigger().metadata(),
            retrieved.trigger().metadata()
        );
    }

    @Test
    void shouldRetrieveEventsInSequenceOrder()
            throws SQLException {

        MarketEvent event = createEvent("GS");

        MarketIncident incident = createIncident(
            "GS",
            AnomalyType.HIGH_LATENCY,
            List.of(
                new RecordedEvent(
                    3, event, BASE_TIME.plusSeconds(3)
                ),
                new RecordedEvent(
                    1, event, BASE_TIME.plusSeconds(1)
                ),
                new RecordedEvent(
                    2, event, BASE_TIME.plusSeconds(2)
                )
            )
        );

        repository.save(incident);

        MarketIncident retrieved =
            repository.findById(
                incident.incidentId()
            ).orElseThrow();

        List<Long> sequences =
            retrieved.events()
                .stream()
                .map(RecordedEvent::sequence)
                .toList();

        assertEquals(
            List.of(1L, 2L, 3L),
            sequences
        );
    }

    @Test
    void shouldRollbackEntireIncidentOnFailure()
            throws SQLException {

        MarketEvent event = createEvent("AAPL");

        MarketIncident incident = createIncident(
            "AAPL",
            AnomalyType.HIGH_LATENCY,
            List.of(
                new RecordedEvent(
                    1, event, BASE_TIME
                ),
                new RecordedEvent(
                    1, event,
                    BASE_TIME.plusMillis(100)
                )
            )
        );

        assertThrows(
            SQLException.class,
            () -> repository.save(incident)
        );

        assertEquals(0, repository.count());

        assertTrue(
            repository.findById(
                incident.incidentId()
            ).isEmpty()
        );

        try (
            Connection connection =
                database.getConnection();

            Statement statement =
                connection.createStatement();

            ResultSet result =
                statement.executeQuery(
                    "SELECT COUNT(*) FROM incident_events"
                )
        ) {

            assertTrue(result.next());

            assertEquals(0, result.getLong(1));
        }
    }

    @Test
    void shouldPreventConcurrentDuplicateInserts()
            throws Exception {

        MarketIncident incident =
            createIncident("AAPL");

        int threadCount = 10;

        ExecutorService executor =
            Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready =
            new CountDownLatch(threadCount);

        CountDownLatch start =
            new CountDownLatch(1);

        List<Future<Boolean>> futures =
            new ArrayList<>();

        try {

            for (int i = 0; i < threadCount; i++) {

                futures.add(
                    executor.submit(() -> {

                        ready.countDown();

                        start.await();

                        return repository.save(incident);
                    })
                );
            }

            assertTrue(
                ready.await(5, TimeUnit.SECONDS)
            );

            start.countDown();

            int successfulInserts = 0;

            for (Future<Boolean> future : futures) {

                if (future.get(15, TimeUnit.SECONDS)) {

                    successfulInserts++;
                }
            }

            assertEquals(1, successfulInserts);

            assertEquals(1, repository.count());

        } finally {

            start.countDown();

            executor.shutdownNow();

            executor.awaitTermination(
                10, TimeUnit.SECONDS
            );
        }
    }

    @Test
    void shouldFilterIncidentsBySymbol()
            throws SQLException {

        repository.save(createIncident("AAPL"));

        repository.save(createIncident("NVDA"));

        repository.save(createIncident("AAPL"));

        List<MarketIncident> incidents =
            repository.findBySymbol("AAPL", 10);

        assertEquals(2, incidents.size());

        assertTrue(
            incidents.stream().allMatch(
                incident ->
                    incident.symbol().equals("AAPL")
            )
        );
    }

    @Test
    void shouldFilterByAnomalyType()
            throws SQLException {

        repository.save(createIncident("AAPL"));

        repository.save(
            createIncident(
                "NVDA",
                AnomalyType.PRICE_SPIKE,
                List.of()
            )
        );

        List<MarketIncident> incidents =
            repository.findByAnomalyType(
                AnomalyType.PRICE_SPIKE,
                10
            );

        assertEquals(1, incidents.size());

        assertEquals(
            AnomalyType.PRICE_SPIKE,
            incidents.getFirst().trigger().type()
        );
    }

    @Test
    void shouldRespectQueryLimit()
            throws SQLException {

        for (int i = 0; i < 5; i++) {

            repository.save(
                createIncident("JPM")
            );
        }

        assertEquals(
            3,
            repository.findLatest(3).size()
        );
    }

    @Test
    void shouldReturnEmptyForUnknownIncident()
            throws SQLException {

        assertTrue(
            repository.findById(
                UUID.randomUUID()
            ).isEmpty()
        );
    }

    @Test
    void shouldRejectActiveIncident() {

        MarketIncident completed =
            createIncident("AAPL");

        MarketIncident active =
            new MarketIncident(
                completed.incidentId(),
                completed.symbol(),
                completed.trigger(),
                IncidentStatus.RECORDING,
                completed.captureStart(),
                completed.captureEnd(),
                completed.events()
            );

        assertThrows(
            IllegalArgumentException.class,
            () -> repository.save(active)
        );
    }

    @Test
    void shouldRejectInvalidQueryLimits() {

        assertThrows(
            IllegalArgumentException.class,
            () -> repository.findLatest(0)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> repository.findLatest(-1)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> repository.findLatest(101)
        );
    }
}