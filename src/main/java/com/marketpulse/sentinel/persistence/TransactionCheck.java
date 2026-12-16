package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class TransactionCheck {

    private static MarketEvent createTrade(String symbol) {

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

    public static void main(String[] args)
            throws SQLException {

        try (DatabaseConnection database = new DatabaseConnection()) {

            TradeRepository repository = new PostgresTradeRepository(database);

            long before = repository.count();

            List<MarketEvent> trades = List.of(
                    createTrade("TEST"),
                    createTrade("TEST"),
                    createTrade("INVALID_SYMBOL_LONGER_THAN_20"),
                    createTrade("TEST"));

            boolean failed = false;

            try {

                repository.saveBatch(trades);

            } catch (SQLException e) {

                failed = true;

                System.out.println(
                        "Transaction failed: " + e.getMessage());
            }

            long after = repository.count();

            System.out.println("Rows before: " + before);
            System.out.println("Rows after: " + after);
            System.out.println("Rows added: " + (after - before));

            if (failed && before == after) {

                System.out.println("ROLLBACK TEST PASSED");

            } else {

                throw new IllegalStateException(
                        "ROLLBACK TEST FAILED");
            }
        }
    }
}