package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.anomaly.*;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.persistence.*;
import com.marketpulse.sentinel.replay.*;

import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PostgresReplayPipelineIT {

    private static final Instant BASE =
            Instant.parse("2026-12-15T15:00:00Z");

    private static DatabaseConnection database;

    private static IncidentRepository repository;

    private ReplayService replayService;

    private final List<UUID> insertedIds =
            new ArrayList<>();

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

        replayService = new ReplayService(
                repository,
                new HistoricalReplayEngine(),
                new AnomalyComparator()
        );
    }

    @AfterEach
    void cleanUp() throws SQLException {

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

            for (UUID incidentId : insertedIds) {

                statement.setObject(1, incidentId);

                statement.executeUpdate();
            }
        }

        insertedIds.clear();
    }

    @AfterAll
    static void closeDatabase() {

        if (database != null) {

            database.close();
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

        insertedIds.add(incident.incidentId());

        assertTrue(repository.save(incident));

        return incident;
    }

    @Test
    void persistsCapturedIncident()
            throws SQLException {

        MarketIncident original =
                persistIncident();

        MarketIncident restored =
                repository.findById(
                        original.incidentId()
                ).orElseThrow();

        assertEquals(
                original.incidentId(),
                restored.incidentId()
        );

        assertEquals(
                IncidentStatus.COMPLETED,
                restored.status()
        );

        assertEquals(5, restored.eventCount());

        assertEquals(
                original.trigger().metadata(),
                restored.trigger().metadata()
        );
    }

    @Test
    void preservesFinancialPrecision()
            throws SQLException {

        MarketIncident original =
                persistIncident();

        MarketIncident restored =
                repository.findById(
                        original.incidentId()
                ).orElseThrow();

        for (RecordedEvent recorded :
                restored.events()) {

            assertEquals(
                    new BigDecimal("250.123456789"),
                    recorded.event().price()
            );

            assertEquals(
                    new BigDecimal("100.25"),
                    recorded.event().quantity()
            );
        }
    }

    @Test
    void preservesHistoricalEventOrdering()
            throws SQLException {

        MarketIncident original =
                persistIncident();

        MarketIncident restored =
                repository.findById(
                        original.incidentId()
                ).orElseThrow();

        assertEquals(
                original.events(),
                restored.events()
        );

        List<String> tradeIds =
                restored.events()
                        .stream()
                        .map(e -> e.event().tradeId())
                        .toList();

        assertEquals(
                List.of(
                        "T1", "T2", "T3", "T4", "T5"
                ),
                tradeIds
        );
    }

    @Test
    void replaysIncidentDirectlyFromDatabase()
            throws SQLException {

        MarketIncident incident =
                persistIncident();

        ReplayReport report =
                replayService.replay(
                        ReplayRequest.instant(
                                incident.incidentId()
                        )
                );

        assertTrue(report.isSuccessful());

        assertEquals(
                ReplayStatus.COMPLETED,
                report.execution().status()
        );

        assertEquals(
                5,
                report.execution().processedEvents()
        );

        assertEquals(
                0,
                report.execution().failedEvents()
        );
    }

    @Test
    void reproducesOriginalCriticalAnomaly()
            throws SQLException {

        MarketIncident incident =
                persistIncident();

        ReplayReport report =
                replayService.replay(
                        ReplayRequest.instant(
                                incident.incidentId()
                        )
                );

        assertTrue(report.isReproduced());

        assertTrue(report.isExactMatch());

        assertEquals(
                AnomalyMatchLevel.EXACT_MATCH,
                report.comparison().matchLevel()
        );

        ReplayedAnomaly reproduced =
                report.comparison()
                        .matchedAnomaly()
                        .orElseThrow();

        assertEquals(
                AnomalyType.HIGH_LATENCY,
                reproduced.anomaly().type()
        );

        assertEquals(
                AnomalySeverity.CRITICAL,
                reproduced.anomaly().severity()
        );

        assertEquals(
                "T3",
                reproduced.anomaly()
                        .metadata()
                        .get("tradeId")
        );
    }

    @Test
    void repeatedReplayProducesConsistentResults()
            throws SQLException {

        MarketIncident incident =
                persistIncident();

        ReplayRequest request =
                ReplayRequest.instant(
                        incident.incidentId()
                );

        ReplayReport first =
                replayService.replay(request);

        ReplayReport second =
                replayService.replay(request);

        assertTrue(first.isExactMatch());

        assertTrue(second.isExactMatch());

        assertNotEquals(
                first.execution().replayId(),
                second.execution().replayId()
        );

        assertEquals(
                first.execution().anomalyCount(),
                second.execution().anomalyCount()
        );

        assertEquals(
                first.execution().processedEvents(),
                second.execution().processedEvents()
        );

        assertEquals(
                first.comparison().matchLevel(),
                second.comparison().matchLevel()
        );
    }

    @Test
    void replayDoesNotModifyStoredIncident()
            throws SQLException {

        MarketIncident incident =
                persistIncident();

        MarketIncident before =
                repository.findById(
                        incident.incidentId()
                ).orElseThrow();

        replayService.replay(
                ReplayRequest.instant(
                        incident.incidentId()
                )
        );

        MarketIncident after =
                repository.findById(
                        incident.incidentId()
                ).orElseThrow();

        assertEquals(before, after);
    }

    @Test
    void preventsDuplicateIncidentPersistence()
            throws SQLException {

        MarketIncident incident =
                persistIncident();

        assertFalse(repository.save(incident));

        MarketIncident restored =
                repository.findById(
                        incident.incidentId()
                ).orElseThrow();

        assertEquals(5, restored.eventCount());
    }

    @Test
    void rejectsReplayForUnknownIncident() {

        UUID missingId = UUID.randomUUID();

        assertThrows(
                IncidentNotFoundException.class,
                () -> replayService.replay(
                        ReplayRequest.instant(missingId)
                )
        );
    }

    @Test
    void acceleratedReplayPreservesAnomalyReproduction()
            throws SQLException {

        MarketIncident incident =
                persistIncident();

        ReplayReport report =
                replayService.replay(
                        ReplayRequest.accelerated(
                                incident.incidentId(),
                                1000
                        )
                );

        assertTrue(report.isSuccessful());

        assertTrue(report.isExactMatch());

        assertEquals(
                ReplayMode.ACCELERATED,
                report.execution().mode()
        );

        assertEquals(
                5,
                report.execution().processedEvents()
        );
    }
}