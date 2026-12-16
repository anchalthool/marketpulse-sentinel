package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.model.MarketEvent;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.type.TypeReference;

import java.sql.*;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;

import java.time.ZoneOffset;

public class PostgresIncidentRepository
        implements IncidentRepository {

    private final DatabaseConnection database;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SELECT_INCIDENTS = """
            SELECT
                incident_id,
                symbol,
                anomaly_id,
                anomaly_type,
                severity,
                detected_at,
                description,
                metadata,
                status,
                capture_start,
                capture_end,
                event_count
            FROM market_incidents
            """;

    private static final String SELECT_EVENTS = """
            SELECT
                sequence_number,
                exchange,
                symbol,
                trade_id,
                price,
                quantity,
                event_time,
                received_time,
                recorded_at
            FROM incident_events
            WHERE incident_id = ?
            ORDER BY sequence_number ASC
            """;
    private static final int BATCH_SIZE = 1000;

    private static final String INSERT_INCIDENT = """
            INSERT INTO market_incidents (
                incident_id,
                symbol,
                anomaly_id,
                anomaly_type,
                severity,
                detected_at,
                description,
                metadata,
                status,
                capture_start,
                capture_end,
                event_count
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB),
                    ?, ?, ?, ?)
            ON CONFLICT (incident_id) DO NOTHING
            """;

    private static final String INSERT_EVENT = """
            INSERT INTO incident_events (
                incident_id,
                sequence_number,
                exchange,
                symbol,
                trade_id,
                price,
                quantity,
                event_time,
                received_time,
                recorded_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private void insertEvents(
            Connection connection,
            MarketIncident incident) throws SQLException {

        try (
                PreparedStatement statement = connection.prepareStatement(
                        INSERT_EVENT)) {

            int pending = 0;

            for (RecordedEvent recorded : incident.events()) {

                bindEvent(
                        statement,
                        incident.incidentId(),
                        recorded);

                statement.addBatch();

                pending++;

                if (pending == BATCH_SIZE) {

                    executeEventBatch(statement);

                    pending = 0;
                }
            }

            if (pending > 0) {

                executeEventBatch(statement);
            }
        }
    }

    private void bindEvent(
            PreparedStatement statement,
            UUID incidentId,
            RecordedEvent recorded) throws SQLException {

        MarketEvent event = recorded.event();

        statement.setObject(
                1, incidentId);

        statement.setLong(
                2, recorded.sequence());

        statement.setString(
                3, event.exchange());

        statement.setString(
                4, event.symbol());

        statement.setString(
                5, event.tradeId());

        statement.setBigDecimal(
                6, event.price());

        statement.setBigDecimal(
                7, event.quantity());

        statement.setObject(
                8,
                event.eventTime()
                        .atOffset(ZoneOffset.UTC));

        statement.setObject(
                9,
                event.receivedTime()
                        .atOffset(ZoneOffset.UTC));

        statement.setObject(
                10,
                recorded.recordedAt()
                        .atOffset(ZoneOffset.UTC));
    }

    private void executeEventBatch(
            PreparedStatement statement)
            throws SQLException {

        int[] results = statement.executeBatch();

        for (int result : results) {

            if (result != 1
                    && result != Statement.SUCCESS_NO_INFO) {

                throw new SQLException(
                        "Unexpected event insertion result: "
                                + result);
            }
        }

        statement.clearBatch();
    }

    private boolean insertIncident(
            Connection connection,
            MarketIncident incident) throws SQLException {

        MarketAnomaly anomaly = incident.trigger();

        try (
                PreparedStatement statement = connection.prepareStatement(
                        INSERT_INCIDENT)) {

            statement.setObject(
                    1, incident.incidentId());

            statement.setString(
                    2, incident.symbol());

            statement.setObject(
                    3, anomaly.anomalyId());

            statement.setString(
                    4, anomaly.type().name());

            statement.setString(
                    5, anomaly.severity().name());

            statement.setObject(
                    6,
                    anomaly.detectedAt()
                            .atOffset(ZoneOffset.UTC));

            statement.setString(
                    7, anomaly.description());

            statement.setString(
                    8,
                    objectMapper.writeValueAsString(
                            anomaly.metadata()));

            statement.setString(
                    9, incident.status().name());

            statement.setObject(
                    10,
                    incident.captureStart()
                            .atOffset(ZoneOffset.UTC));

            statement.setObject(
                    11,
                    incident.captureEnd()
                            .atOffset(ZoneOffset.UTC));

            statement.setInt(
                    12, incident.eventCount());

            return statement.executeUpdate() == 1;
        }
    }

    public PostgresIncidentRepository(
            DatabaseConnection database) {

        this.database = Objects.requireNonNull(database);
    }

    @Override
    public boolean save(MarketIncident incident)
            throws SQLException {

        Objects.requireNonNull(incident);

        if (incident.status() == IncidentStatus.RECORDING) {

            throw new IllegalArgumentException(
                    "Cannot persist an active incident");
        }

        try (
                Connection connection = database.getConnection()) {

            connection.setAutoCommit(false);

            try {

                boolean inserted = insertIncident(connection, incident);

                if (!inserted) {

                    connection.rollback();

                    return false;
                }

                insertEvents(connection, incident);

                connection.commit();

                return true;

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

    @Override
    public Optional<MarketIncident> findById(
            UUID incidentId) throws SQLException {

        Objects.requireNonNull(incidentId);

        String sql = SELECT_INCIDENTS
                + " WHERE incident_id = ?";

        List<MarketIncident> incidents = queryIncidents(sql, incidentId);

        return incidents.stream().findFirst();
    }

    @Override
    public List<MarketIncident> findLatest(
            int limit) throws SQLException {

        validateLimit(limit);

        String sql = SELECT_INCIDENTS + """
                ORDER BY detected_at DESC, incident_id DESC
                LIMIT ?
                """;

        return queryIncidents(sql, limit);
    }

    @Override
    public List<MarketIncident> findBySymbol(
            String symbol,
            int limit) throws SQLException {

        Objects.requireNonNull(symbol);

        validateLimit(limit);

        String sql = SELECT_INCIDENTS + """
                WHERE symbol = ?
                ORDER BY detected_at DESC, incident_id DESC
                LIMIT ?
                """;

        return queryIncidents(
                sql,
                symbol,
                limit);
    }

    @Override
    public List<MarketIncident> findByAnomalyType(
            AnomalyType type,
            int limit) throws SQLException {

        Objects.requireNonNull(type);

        validateLimit(limit);

        String sql = SELECT_INCIDENTS + """
                WHERE anomaly_type = ?
                ORDER BY detected_at DESC, incident_id DESC
                LIMIT ?
                """;

        return queryIncidents(
                sql,
                type.name(),
                limit);
    }

    @Override
    public long count() throws SQLException {

        String sql = "SELECT COUNT(*) FROM market_incidents";

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql);

                ResultSet result = statement.executeQuery()) {

            result.next();

            return result.getLong(1);
        }
    }

    private List<MarketIncident> queryIncidents(
            String sql,
            Object... parameters) throws SQLException {

        List<MarketIncident> incidents = new ArrayList<>();

        try (
                Connection connection = database.getConnection();

                PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int i = 0; i < parameters.length; i++) {

                statement.setObject(
                        i + 1,
                        parameters[i]);
            }

            try (
                    ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    incidents.add(
                            mapIncident(
                                    connection,
                                    result));
                }
            }
        }

        return List.copyOf(incidents);
    }

    private MarketIncident mapIncident(
            Connection connection,
            ResultSet result) throws SQLException {

        UUID incidentId = result.getObject(
                "incident_id",
                UUID.class);

        String symbol = result.getString("symbol");

        Map<String, String> metadata = deserializeMetadata(
                result.getString("metadata"));

        MarketAnomaly anomaly = new MarketAnomaly(

                result.getObject(
                        "anomaly_id",
                        UUID.class),

                AnomalyType.valueOf(
                        result.getString("anomaly_type")),

                AnomalySeverity.valueOf(
                        result.getString("severity")),

                symbol,

                readInstant(result, "detected_at"),

                result.getString("description"),

                metadata);

        List<RecordedEvent> events = findEvents(connection, incidentId);

        if (events.size() != result.getInt("event_count")) {

            throw new SQLException(
                    "Incident event count mismatch: "
                            + incidentId);
        }

        return new MarketIncident(

                incidentId,

                symbol,

                anomaly,

                IncidentStatus.valueOf(
                        result.getString("status")),

                readInstant(result, "capture_start"),

                readInstant(result, "capture_end"),

                events);
    }

    private List<RecordedEvent> findEvents(
            Connection connection,
            UUID incidentId) throws SQLException {

        List<RecordedEvent> events = new ArrayList<>();

        try (
                PreparedStatement statement = connection.prepareStatement(
                        SELECT_EVENTS)) {

            statement.setObject(1, incidentId);

            try (
                    ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    MarketEvent event = new MarketEvent(

                            result.getString("exchange"),

                            result.getString("symbol"),

                            result.getString("trade_id"),

                            result.getBigDecimal("price"),

                            result.getBigDecimal("quantity"),

                            readInstant(
                                    result,
                                    "event_time"),

                            readInstant(
                                    result,
                                    "received_time"));

                    RecordedEvent recorded = new RecordedEvent(

                            result.getLong(
                                    "sequence_number"),

                            event,

                            readInstant(
                                    result,
                                    "recorded_at"));

                    events.add(recorded);
                }
            }
        }

        return List.copyOf(events);
    }

    private Map<String, String> deserializeMetadata(
            String json) throws SQLException {

        try {

            return objectMapper.readValue(
                    json,
                    new TypeReference<Map<String, String>>() {
                    });

        } catch (RuntimeException e) {

            throw new SQLException(
                    "Invalid anomaly metadata",
                    e);
        }
    }

    private Instant readInstant(
            ResultSet result,
            String column) throws SQLException {

        return result.getObject(
                column,
                OffsetDateTime.class).toInstant();
    }

    private void validateLimit(int limit) {

        if (limit <= 0 || limit > 100) {

            throw new IllegalArgumentException(
                    "Limit must be between 1 and 100");
        }
    }
}