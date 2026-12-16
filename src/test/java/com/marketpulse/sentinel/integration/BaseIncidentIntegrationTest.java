package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.persistence.IncidentRepository;

import org.junit.jupiter.api.AfterEach;

import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

abstract class BaseIncidentIntegrationTest
        extends BaseIntegrationTest {

    @Autowired
    protected IncidentRepository incidentRepository;

    private final Set<UUID> createdIncidentIds =
            new LinkedHashSet<>();

    // =========================================
    // Persist and track test incidents
    // =========================================

    protected MarketIncident persistIncident(
            MarketIncident incident
    ) throws SQLException {

        UUID incidentId = incident.incidentId();

        try (
                Connection connection =
                        databaseConnection.getConnection()
        ) {

            DatabaseSafetyGuard.requireTestDatabase(
                    connection
            );
        }

        boolean saved = incidentRepository.save(incident);

        assertTrue(
                saved,
                "Failed to persist test incident: " + incidentId
        );

        createdIncidentIds.add(incidentId);

        return incident;
    }

    // =========================================
    // Automatic test cleanup
    // =========================================

    @AfterEach
    void deleteCreatedIncidents() throws SQLException {

        if (createdIncidentIds.isEmpty()) {
            return;
        }

        try (
                Connection connection =
                        databaseConnection.getConnection()
        ) {

            DatabaseSafetyGuard.requireTestDatabase(
                    connection
            );

            connection.setAutoCommit(false);

            try {

                deleteIncidentEvents(connection);

                deleteIncidentRecords(connection);

                connection.commit();

                createdIncidentIds.clear();

            } catch (SQLException | RuntimeException e) {

                try {

                    connection.rollback();

                } catch (SQLException rollbackException) {

                    e.addSuppressed(rollbackException);
                }

                throw e;
            }
        }
    }

    // =========================================
    // Delete child records
    // =========================================

    private void deleteIncidentEvents(
            Connection connection
    ) throws SQLException {

        String sql = """
                DELETE FROM incident_events
                WHERE incident_id = ?
                """;

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            for (UUID incidentId : createdIncidentIds) {

                statement.setObject(1, incidentId);

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    // =========================================
    // Delete parent records
    // =========================================

    private void deleteIncidentRecords(
            Connection connection
    ) throws SQLException {

        String sql = """
                DELETE FROM market_incidents
                WHERE incident_id = ?
                """;

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            for (UUID incidentId : createdIncidentIds) {

                statement.setObject(1, incidentId);

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }
}