package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.List;

public class PostgresTradeRepository
        implements TradeRepository {

    private final DatabaseConnection database;

    public PostgresTradeRepository(
            DatabaseConnection database) {

        this.database = database;
    }

    @Override
    public boolean save(MarketEvent event)
            throws SQLException {

        String sql = """
                INSERT INTO market_trades (
                    trade_id,
                    symbol,
                    exchange,
                    price,
                    quantity,
                    event_time,
                    received_time
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT ON CONSTRAINT unique_market_trade
                DO NOTHING
                """;

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, event.tradeId());
            statement.setString(2, event.symbol());
            statement.setString(3, event.exchange());

            statement.setBigDecimal(4, event.price());
            statement.setBigDecimal(5, event.quantity());

            statement.setObject(
                    6,
                    event.eventTime().atOffset(ZoneOffset.UTC));

            statement.setObject(
                    7,
                    event.receivedTime().atOffset(ZoneOffset.UTC));

            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public List<MarketEvent> findLatestBySymbol(
            String symbol,
            int limit) throws SQLException {

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Limit must be positive");
        }

        String sql = """
                SELECT trade_id,
                       symbol,
                       exchange,
                       price,
                       quantity,
                       event_time,
                       received_time
                FROM market_trades
                WHERE symbol = ?
                ORDER BY event_time DESC, id DESC
                LIMIT ?
                """;

        List<MarketEvent> trades = new ArrayList<>();

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, symbol);
            statement.setInt(2, limit);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    trades.add(mapRow(result));
                }
            }
        }

        return trades;
    }

    @Override
    public long count() throws SQLException {

        String sql = """
                SELECT COUNT(*) FROM market_trades
                """;

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql);

                ResultSet result = statement.executeQuery()) {

            result.next();

            return result.getLong(1);
        }
    }

    @Override
    public int[] saveBatch(List<MarketEvent> events)
            throws SQLException {

        if (events.isEmpty()) {
            return new int[0];
        }

        String sql = """
                INSERT INTO market_trades (
                    trade_id,
                    symbol,
                    exchange,
                    price,
                    quantity,
                    event_time,
                    received_time
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT ON CONSTRAINT unique_market_trade
                DO NOTHING
                """;

        try (Connection connection = database.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                for (MarketEvent event : events) {

                    statement.setString(1, event.tradeId());
                    statement.setString(2, event.symbol());
                    statement.setString(3, event.exchange());

                    statement.setBigDecimal(4, event.price());
                    statement.setBigDecimal(5, event.quantity());

                    statement.setObject(
                            6,
                            event.eventTime().atOffset(ZoneOffset.UTC));

                    statement.setObject(
                            7,
                            event.receivedTime().atOffset(ZoneOffset.UTC));

                    statement.addBatch();
                }

                int[] results = statement.executeBatch();

                connection.commit();

                return results;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
    }

    private MarketEvent mapRow(ResultSet result)
            throws SQLException {

        return new MarketEvent(

                result.getString("exchange"),

                result.getString("symbol"),

                result.getString("trade_id"),

                result.getBigDecimal("price"),

                result.getBigDecimal("quantity"),

                result.getObject(
                        "event_time",
                        OffsetDateTime.class).toInstant(),

                result.getObject(
                        "received_time",
                        OffsetDateTime.class).toInstant());
    }
}