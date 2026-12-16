package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.persistence.*;

import org.junit.jupiter.api.*;

import java.sql.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class ReplayServiceIT {

    private static DatabaseConnection database;

    private static IncidentRepository repository;

    private static ReplayService service;

    private UUID insertedId;

    @BeforeAll
    static void open() throws SQLException {

        database = new DatabaseConnection(
                "jdbc:postgresql://localhost:5432/marketpulse_test",
                System.getenv("DB_USER"),
                System.getenv("DB_PASSWORD")
        );

        try (
                Connection connection = database.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT current_database()")
        ) {

            assertTrue(result.next());

            assertEquals(
                    "marketpulse_test",
                    result.getString(1)
            );
        }

        repository =
                new PostgresIncidentRepository(database);

        service = new ReplayService(
                repository,
                new HistoricalReplayEngine(),
                new AnomalyComparator()
        );
    }

    @AfterEach
    void cleanup() throws SQLException {

        if (insertedId != null) {

            try (
                    Connection connection =
                            database.getConnection();

                    PreparedStatement statement =
                            connection.prepareStatement(
                                    """
                                    DELETE FROM market_incidents
                                    WHERE incident_id = ?
                                    """
                            )
            ) {

                statement.setObject(1, insertedId);

                statement.executeUpdate();
            }
        }
    }

    @AfterAll
    static void close() {

        if (database != null) {

            database.close();
        }
    }

    private MarketIncident seed() throws SQLException {

        MarketIncident incident = sample();

        assertTrue(repository.save(incident));

        insertedId = incident.incidentId();

        return incident;
    }

    @Test
    void replaysPersistedIncident() throws SQLException {

        MarketIncident incident = seed();

        ReplayReport report = service.replay(
                ReplayRequest.instant(incident.incidentId())
        );

        assertTrue(report.isSuccessful());

        assertEquals(
                4,
                report.execution().processedEvents()
        );

        assertEquals(
                2,
                report.execution().anomalyCount()
        );
    }

    @Test
    void preservesOriginalTrigger() throws SQLException {

        MarketIncident incident = seed();

        ReplayReport report = service.replay(
                ReplayRequest.instant(incident.incidentId())
        );

        assertEquals(
                incident.trigger(),
                report.execution().originalTrigger()
        );

        assertTrue(report.isReproduced());
    }

    @Test
    void missingIncident() {

        assertThrows(
                IncidentNotFoundException.class,
                () -> service.replay(
                        ReplayRequest.instant(UUID.randomUUID())
                )
        );
    }
}