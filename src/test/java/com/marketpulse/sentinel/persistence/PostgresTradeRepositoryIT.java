package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PostgresTradeRepositoryIT {

    private static DatabaseConnection database;

    private TradeRepository repository;

    @BeforeAll
    static void setupDatabase() throws SQLException {

        database = new DatabaseConnection(
                "jdbc:postgresql://localhost:5432/marketpulse_test",
                System.getenv("DB_USER"),
                System.getenv("DB_PASSWORD"));

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(
                        "SELECT current_database()");

                ResultSet result = statement.executeQuery()) {

            assertTrue(result.next());

            assertEquals(
                    "marketpulse_test",
                    result.getString(1));
        }
    }

    @BeforeEach
    void setup() throws SQLException {

        repository = new PostgresTradeRepository(database);

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM market_trades")) {

            statement.executeUpdate();
        }
    }

    @AfterAll
    static void closeDatabase() {

        if (database != null) {
            database.close();
        }
    }

    private MarketEvent createTrade(String symbol) {

        Instant now = Instant.now();

        return new MarketEvent(
                "TEST",
                symbol,
                UUID.randomUUID().toString(),
                new BigDecimal("150.25"),
                new BigDecimal("100"),
                now,
                now.plusMillis(50));
    }

    @Test
    void shouldInsertTrade() throws SQLException {

        MarketEvent event = createTrade("AAPL");

        assertTrue(repository.save(event));

        assertEquals(1, repository.count());
    }

    @Test
    void shouldPreventDuplicateTrades()
            throws SQLException {

        MarketEvent event = createTrade("AAPL");

        assertTrue(repository.save(event));

        assertFalse(repository.save(event));

        assertEquals(1, repository.count());
    }

    @Test
    void shouldRetrieveTradesBySymbol()
            throws SQLException {

        repository.save(createTrade("AAPL"));
        repository.save(createTrade("AAPL"));
        repository.save(createTrade("NVDA"));

        List<MarketEvent> trades = repository.findLatestBySymbol("AAPL", 10);

        assertEquals(2, trades.size());

        assertTrue(
                trades.stream().allMatch(
                        event -> event.symbol().equals("AAPL")));
    }

    @Test
    void shouldRespectQueryLimit()
            throws SQLException {

        repository.save(createTrade("AAPL"));
        repository.save(createTrade("AAPL"));
        repository.save(createTrade("AAPL"));

        assertEquals(
                2,
                repository.findLatestBySymbol("AAPL", 2).size());
    }

    @Test
    void shouldPreserveFinancialPrecision()
            throws SQLException {

        MarketEvent event = createTrade("AAPL");

        repository.save(event);

        MarketEvent stored = repository.findLatestBySymbol("AAPL", 1).get(0);

        assertEquals(
                0,
                event.price().compareTo(stored.price()));

        assertEquals(
                0,
                event.quantity().compareTo(stored.quantity()));

        assertEquals(
                0,
                event.notionalValue()
                        .compareTo(stored.notionalValue()));
    }

    @Test
    void shouldInsertBatch() throws SQLException {

        List<MarketEvent> events = List.of(
                createTrade("AAPL"),
                createTrade("NVDA"),
                createTrade("GS"));

        repository.saveBatch(events);

        assertEquals(3, repository.count());
    }

    @Test
    void shouldPreventDuplicatesWithinBatch()
            throws SQLException {

        MarketEvent event = createTrade("AAPL");

        repository.saveBatch(
                List.of(event, event, event));

        assertEquals(1, repository.count());
    }

    @Test
    void shouldRollbackEntireBatchOnFailure()
            throws SQLException {

        List<MarketEvent> events = List.of(
                createTrade("AAPL"),
                createTrade("NVDA"),
                createTrade("INVALID_SYMBOL_LONGER_THAN_20"));

        assertThrows(
                SQLException.class,
                () -> repository.saveBatch(events));

        assertEquals(0, repository.count());
    }

    @Test
    void shouldHandleEmptyBatch()
            throws SQLException {

        int[] results = repository.saveBatch(List.of());

        assertEquals(0, results.length);

        assertEquals(0, repository.count());
    }

    @Test
    void shouldPreventConcurrentDuplicateInserts()
            throws Exception {

        int threadCount = 10;

        MarketEvent event = createTrade("AAPL");

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready = new CountDownLatch(threadCount);

        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> futures = new ArrayList<>();

        try {

            for (int i = 0; i < threadCount; i++) {

                futures.add(executor.submit(() -> {

                    ready.countDown();

                    start.await();

                    return repository.save(event);
                }));
            }

            assertTrue(
                    ready.await(5, TimeUnit.SECONDS));

            start.countDown();

            int successfulInserts = 0;

            for (Future<Boolean> future : futures) {

                if (future.get(15, TimeUnit.SECONDS)) {

                    successfulInserts++;
                }
            }

            assertEquals(1, successfulInserts);

            assertEquals(1, repository.count());

            System.out.println(
                    "Concurrent requests: " + threadCount);

            System.out.println(
                    "Successful inserts: " + successfulInserts);

            System.out.println(
                    "Duplicates prevented: "
                            + (threadCount - successfulInserts));

        } finally {

            start.countDown();

            executor.shutdownNow();

            executor.awaitTermination(
                    10, TimeUnit.SECONDS);
        }
    }
}