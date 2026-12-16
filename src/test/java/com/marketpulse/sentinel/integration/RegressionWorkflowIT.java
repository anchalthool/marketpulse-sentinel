package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.persistence.*;
import com.marketpulse.sentinel.replay.*;
import com.marketpulse.sentinel.fixture.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RegressionWorkflowIT {

    private static final Instant BASE =
            Instant.parse("2026-12-15T15:00:00Z");

    private static DatabaseConnection database;

    private static IncidentRepository repository;

    private FixtureSerializer serializer;

    private FixtureExporter exporter;

    private FixtureRunner runner;

    private final List<UUID> insertedIds =
            new ArrayList<>();

    @TempDir
    Path tempDir;

    @BeforeAll
    static void connectDatabase() throws SQLException {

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

        repository =
                new PostgresIncidentRepository(database);
    }

    @BeforeEach
    void setUp() {

        serializer = new FixtureSerializer();

        exporter = new FixtureExporter(
                repository,
                new HistoricalReplayEngine(),
                serializer
        );

        runner = new FixtureRunner(
                new HistoricalReplayEngine(),
                serializer
        );
    }

    @AfterEach
    void cleanUp() throws SQLException {

        for (UUID incidentId : insertedIds) {

            deleteIncident(incidentId);
        }

        insertedIds.clear();
    }

    @AfterAll
    static void closeDatabase() {

        if (database != null) {

            database.close();
        }
    }

    private void deleteIncident(UUID incidentId)
            throws SQLException {

        String sql = """
                DELETE FROM market_incidents
                WHERE incident_id = ?
                """;

        try (
                Connection connection =
                        database.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(1, incidentId);

            statement.executeUpdate();
        }
    }

    private MarketEvent trade(
            String tradeId,
            long offsetSeconds,
            long latencyMillis) {

        Instant receivedTime =
                BASE.plusSeconds(offsetSeconds);

        return new MarketEvent(
                "TEST",
                "AAPL",
                tradeId,
                new BigDecimal("250.123456789"),
                new BigDecimal("100.25"),
                receivedTime.minusMillis(latencyMillis),
                receivedTime
        );
    }

    private MarketIncident generateIncident() {

        IncidentRecorder recorder =
                new IncidentRecorder(
                        Duration.ofSeconds(60),
                        Duration.ofSeconds(60),
                        1000,
                        2000
                );

        AnomalyDetectionEngine anomalyEngine =
                new AnomalyDetectionEngine(
                        new FeedHealthMonitor(3, 5)
                );

        List<MarketEvent> trades = List.of(
                trade("T1", 0, 10),
                trade("T2", 10, 10),
                trade("T3", 20, 2500),
                trade("T4", 30, 10),
                trade("T5", 40, 10)
        );

        for (MarketEvent event : trades) {

            DetectionResult detection =
                    anomalyEngine.detect(event);

            recorder.capture(
                    event,
                    detection,
                    event.receivedTime()
            );
        }

        List<MarketIncident> completed =
                recorder.completeExpiredIncidents(
                        BASE.plusSeconds(81)
                );

        assertEquals(1, completed.size());

        return completed.getFirst();
    }

    private MarketIncident persistIncident()
            throws SQLException {

        MarketIncident incident =
                generateIncident();

        assertTrue(repository.save(incident));

        insertedIds.add(incident.incidentId());

        return incident;
    }

    private RegressionFixture exportFixture(
            MarketIncident incident,
            Path destination) throws Exception {

        return exporter.export(
                incident.incidentId(),
                "AAPL-critical-latency",
                destination
        );
    }

    @Test
    void completesEntireRegressionWorkflow()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        Path destination =
                tempDir.resolve("incident.json");

        RegressionFixture fixture =
                exportFixture(incident, destination);

        assertTrue(Files.exists(destination));

        assertEquals(5, fixture.eventCount());

        assertEquals(
                1,
                fixture.expectedAnomalyCount()
        );

        RegressionFixture restored =
                serializer.read(destination);

        assertEquals(fixture, restored);

        FixtureValidationResult result =
                runner.run(destination);

        assertTrue(result.passed());

        assertEquals(1, result.expectedCount());

        assertEquals(1, result.actualCount());

        assertEquals(0, result.missingCount());

        assertEquals(0, result.unexpectedCount());

        assertEquals(
                5,
                result.execution().processedEvents()
        );
    }

    @Test
    void fixtureWorksAfterOriginalIncidentIsDeleted()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        Path destination =
                tempDir.resolve("portable.json");

        exportFixture(incident, destination);

        deleteIncident(incident.incidentId());

        assertTrue(
                repository.findById(
                        incident.incidentId()
                ).isEmpty()
        );

        FixtureRunner offlineRunner =
                new FixtureRunner(
                        new HistoricalReplayEngine(),
                        new FixtureSerializer()
                );

        FixtureValidationResult result =
                offlineRunner.run(destination);

        assertTrue(result.passed());

        assertEquals(
                5,
                result.execution().processedEvents()
        );
    }

    @Test
    void detectsRegressionInModifiedFixture()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        RegressionFixture original =
                exportFixture(
                        incident,
                        tempDir.resolve("original.json")
                );

        ExpectedAnomaly expected =
                original.expectedAnomalies()
                        .getFirst();

        ExpectedAnomaly changed =
                new ExpectedAnomaly(
                        expected.eventSequence(),
                        expected.type(),
                        AnomalySeverity.WARNING,
                        expected.symbol(),
                        expected.metadata()
                );

        RegressionFixture modified =
                new RegressionFixture(
                        original.schemaVersion(),
                        original.fixtureId(),
                        original.name(),
                        original.exportedAt(),
                        original.incident(),
                        List.of(changed)
                );

        Path destination =
                tempDir.resolve("modified.json");

        serializer.write(modified, destination);

        FixtureValidationResult result =
                runner.run(destination);

        assertFalse(result.passed());

        assertEquals(1, result.missingCount());

        assertEquals(1, result.unexpectedCount());
    }

    @Test
    void repeatedFixtureExecutionIsConsistent()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        Path destination =
                tempDir.resolve("repeatable.json");

        exportFixture(incident, destination);

        for (int i = 0; i < 5; i++) {

            FixtureValidationResult result =
                    runner.run(destination);

            assertTrue(result.passed());

            assertEquals(1, result.actualCount());

            assertEquals(0, result.missingCount());

            assertEquals(0, result.unexpectedCount());
        }
    }

    @Test
    void preservesFinancialPrecisionAcrossWorkflow()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        Path destination =
                tempDir.resolve("precision.json");

        exportFixture(incident, destination);

        RegressionFixture restored =
                serializer.read(destination);

        for (RecordedEvent recorded :
                restored.incident().events()) {

            assertEquals(
                    new BigDecimal("250.123456789"),
                    recorded.event().price()
            );

            assertEquals(
                    new BigDecimal("100.25"),
                    recorded.event().quantity()
            );
        }

        assertTrue(
                runner.run(restored).passed()
        );
    }

    @Test
    void exportedFixturePreservesOriginalEvidence()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        MarketIncident stored =
                repository.findById(
                        incident.incidentId()
                ).orElseThrow();

        Path destination =
                tempDir.resolve("evidence.json");

        exportFixture(incident, destination);

        RegressionFixture restored =
                serializer.read(destination);

        assertEquals(
                stored,
                restored.incident()
        );

        assertEquals(
                AnomalyType.HIGH_LATENCY,
                restored.incident().trigger().type()
        );

        assertEquals(
                "T3",
                restored.incident()
                        .trigger()
                        .metadata()
                        .get("tradeId")
        );

        assertEquals(
                "2500",
                restored.incident()
                        .trigger()
                        .metadata()
                        .get("observedDelayMillis")
        );
    }

    @Test
    void exportsIndependentFixtures()
            throws Exception {

        MarketIncident first =
                persistIncident();

        MarketIncident second =
                persistIncident();

        Path firstPath =
                tempDir.resolve("first.json");

        Path secondPath =
                tempDir.resolve("second.json");

        RegressionFixture firstFixture =
                exportFixture(first, firstPath);

        RegressionFixture secondFixture =
                exportFixture(second, secondPath);

        assertNotEquals(
                firstFixture.fixtureId(),
                secondFixture.fixtureId()
        );

        assertNotEquals(
                firstFixture.incident().incidentId(),
                secondFixture.incident().incidentId()
        );

        assertTrue(runner.run(firstPath).passed());

        assertTrue(runner.run(secondPath).passed());
    }

    @Test
    void regressionExecutionDoesNotModifyFixture()
            throws Exception {

        MarketIncident incident =
                persistIncident();

        Path destination =
                tempDir.resolve("immutable.json");

        exportFixture(incident, destination);

        byte[] before =
                Files.readAllBytes(destination);

        assertTrue(
                runner.run(destination).passed()
        );

        byte[] after =
                Files.readAllBytes(destination);

        assertArrayEquals(before, after);
    }
}