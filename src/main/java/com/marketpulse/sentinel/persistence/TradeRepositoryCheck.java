package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class TradeRepositoryCheck {

    public static void main(String[] args)
            throws SQLException {

        try (DatabaseConnection database =
                new DatabaseConnection()) {

            TradeRepository repository =
                new PostgresTradeRepository(database);

            Instant now = Instant.now();

            MarketEvent event = new MarketEvent(
                "TEST",
                "TEST",
                UUID.randomUUID().toString(),
                new BigDecimal("150.25"),
                new BigDecimal("100"),
                now,
                now.plusMillis(50)
            );

            long before = repository.count();

            boolean firstInsert = repository.save(event);

            boolean duplicateInsert = repository.save(event);

            long after = repository.count();

            System.out.println(
                "First insert: " + firstInsert
            );

            System.out.println(
                "Duplicate insert: " + duplicateInsert
            );

            System.out.println(
                "New rows: " + (after - before)
            );

            List<MarketEvent> trades =
                repository.findLatestBySymbol("TEST", 5);

            for (MarketEvent trade : trades) {

                System.out.println(trade);
            }
        }
    }
}