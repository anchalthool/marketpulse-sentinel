package com.marketpulse.sentinel.integration;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseIsolationIT extends BaseIntegrationTest {

    @Autowired
    private Environment environment;

    // =========================================
    // Database identity
    // =========================================

    @Test
    void shouldConnectOnlyToTestDatabase()
            throws Exception {

        try (
                Connection connection =
                        databaseConnection.getConnection();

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

    @Test
    void shouldPassDatabaseSafetyGuard()
            throws Exception {

        try (Connection connection =
                     databaseConnection.getConnection()) {

            assertDoesNotThrow(
                    () -> DatabaseSafetyGuard
                            .requireTestDatabase(connection)
            );
        }
    }

    // =========================================
    // Spring profile isolation
    // =========================================

    @Test
    void shouldUseTestProfile() {

        assertTrue(
                Arrays.asList(
                        environment.getActiveProfiles()
                ).contains("test")
        );
    }

    @Test
    void shouldDisableLiveMarketRuntime() {

        assertEquals(
                Boolean.FALSE,
                environment.getProperty(
                        "marketpulse.runtime.enabled",
                        Boolean.class
                )
        );
    }

    // =========================================
    // Test database schema
    // =========================================

    @Test
    void shouldContainRequiredDatabaseTables()
            throws Exception {

        try (
                Connection connection =
                        databaseConnection.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery("""
                                SELECT COUNT(*)
                                FROM information_schema.tables
                                WHERE table_schema = 'public'
                                AND table_name IN (
                                    'market_trades',
                                    'market_incidents',
                                    'incident_events'
                                )
                                """)
        ) {

            assertTrue(result.next());

            assertEquals(3, result.getInt(1));
        }
    }

    // =========================================
    // Referential integrity
    // =========================================

    @Test
    void shouldNotContainOrphanedIncidentEvents()
            throws Exception {

        try (
                Connection connection =
                        databaseConnection.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery("""
                                SELECT COUNT(*)
                                FROM incident_events e
                                LEFT JOIN market_incidents i
                                ON e.incident_id = i.incident_id
                                WHERE i.incident_id IS NULL
                                """)
        ) {

            assertTrue(result.next());

            assertEquals(0L, result.getLong(1));
        }
    }
}