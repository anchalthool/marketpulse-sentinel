package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BatchInsertCheck {

    private static List<MarketEvent> generateTrades(int count) {

        List<MarketEvent> events = new ArrayList<>();

        Instant now = Instant.now();

        for (int i = 0; i < count; i++) {

            events.add(new MarketEvent(
                "TEST",
                "TEST",
                UUID.randomUUID().toString(),
                new BigDecimal("150.25"),
                new BigDecimal("100"),
                now.plusMillis(i),
                now.plusMillis(i + 50)
            ));
        }

        return events;
    }

    public static void main(String[] args)
            throws SQLException {

        try (DatabaseConnection database =
                new DatabaseConnection()) {

            TradeRepository repository =
                new PostgresTradeRepository(database);

            int tradeCount = 1000;

            List<MarketEvent> individualTrades =
                generateTrades(tradeCount);

            List<MarketEvent> batchTrades =
                generateTrades(tradeCount);

            // Warm up database connectivity
            repository.count();

            long start = System.nanoTime();

            for (MarketEvent event : individualTrades) {
                repository.save(event);
            }

            double individualMillis =
                (System.nanoTime() - start) / 1_000_000.0;

            start = System.nanoTime();

            int[] results =
                repository.saveBatch(batchTrades);

            double batchMillis =
                (System.nanoTime() - start) / 1_000_000.0;

            System.out.println(
                "Trades per approach: " + tradeCount
            );

            System.out.printf(
                "Individual inserts: %.2f ms%n",
                individualMillis
            );

            System.out.printf(
                "Batch inserts: %.2f ms%n",
                batchMillis
            );

            System.out.printf(
                "Speedup: %.2fx%n",
                individualMillis / batchMillis
            );

            System.out.printf(
                "Individual throughput: %.2f trades/sec%n",
                tradeCount * 1000.0 / individualMillis
            );

            System.out.printf(
                "Batch throughput: %.2f trades/sec%n",
                tradeCount * 1000.0 / batchMillis
            );

            System.out.println(
                "Batch results returned: " + results.length
            );
        }
    }
}