package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.incident.*;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.replay.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.marketpulse.sentinel.fixture.FixtureTestData.*;

class FixtureExporterTest {

    private IncidentRepository repository;

    private FixtureSerializer serializer;

    private FixtureExporter exporter;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {

        repository = mock(IncidentRepository.class);

        serializer = new FixtureSerializer();

        exporter = new FixtureExporter(
                repository,
                new HistoricalReplayEngine(),
                serializer
        );
    }

    @Test
    void createsFixtureFromIncidentObject() {

        MarketIncident incident =
                completedIncident();

        RegressionFixture fixture =
                exporter.createFixture(
                        incident,
                        "latency-regression"
                );

        assertEquals(
                incident,
                fixture.incident()
        );

        assertEquals(
                "latency-regression",
                fixture.name()
        );

        assertEquals(4, fixture.eventCount());

        assertEquals(
                2,
                fixture.expectedAnomalyCount()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void createsFixtureFromRepository()
            throws SQLException {

        MarketIncident incident =
                completedIncident();

        when(repository.findById(
                incident.incidentId()))
                .thenReturn(Optional.of(incident));

        RegressionFixture fixture =
                exporter.createFixture(
                        incident.incidentId(),
                        "database-fixture"
                );

        assertEquals(
                incident.incidentId(),
                fixture.incident().incidentId()
        );

        verify(repository).findById(
                incident.incidentId()
        );
    }

    @Test
    void extractsExpectedAnomalies() {

        RegressionFixture fixture =
                exporter.createFixture(
                        completedIncident(),
                        "test"
                );

        assertTrue(
                fixture.expectedAnomalies()
                        .stream()
                        .anyMatch(a ->
                                a.eventSequence() == 2
                                && a.type()
                                == AnomalyType.HIGH_LATENCY)
        );

        assertTrue(
                fixture.expectedAnomalies()
                        .stream()
                        .anyMatch(a ->
                                a.eventSequence() == 3
                                && a.type()
                                == AnomalyType.DUPLICATE_TRADE)
        );
    }

    @Test
    void rejectsMissingIncident()
            throws SQLException {

        UUID missingId = UUID.randomUUID();

        when(repository.findById(missingId))
                .thenReturn(Optional.empty());

        assertThrows(
                IncidentNotFoundException.class,
                () -> exporter.createFixture(
                        missingId,
                        "missing"
                )
        );
    }

    @Test
    void rejectsRecordingIncident() {

        assertThrows(
                IllegalArgumentException.class,
                () -> exporter.createFixture(
                        incident(IncidentStatus.RECORDING),
                        "test"
                )
        );
    }

    @Test
    void rejectsFailedIncident() {

        assertThrows(
                IllegalArgumentException.class,
                () -> exporter.createFixture(
                        incident(IncidentStatus.FAILED),
                        "test"
                )
        );
    }

    @Test
    void rejectsBlankName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> exporter.createFixture(
                        completedIncident(),
                        " "
                )
        );
    }

    @Test
    void propagatesDatabaseFailure()
            throws SQLException {

        UUID incidentId = UUID.randomUUID();

        when(repository.findById(incidentId))
                .thenThrow(
                        new SQLException(
                                "Database unavailable"
                        )
                );

        assertThrows(
                SQLException.class,
                () -> exporter.createFixture(
                        incidentId,
                        "test"
                )
        );
    }

    @Test
    void rejectsUnsuccessfulBaselineReplay() {

        HistoricalReplayEngine failingEngine =
                mock(HistoricalReplayEngine.class);

        when(failingEngine.replay(
                any(MarketIncident.class),
                any(ReplayRequest.class)))
                .thenReturn(
                        execution(
                                ReplayStatus.FAILED,
                                4,
                                1,
                                1
                        )
                );

        FixtureExporter failingExporter =
                new FixtureExporter(
                        repository,
                        failingEngine,
                        serializer
                );

        assertThrows(
                IllegalStateException.class,
                () -> failingExporter.createFixture(
                        completedIncident(),
                        "test"
                )
        );
    }

    @Test
    void exportsFixtureToFile()
            throws Exception {

        MarketIncident incident =
                completedIncident();

        when(repository.findById(
                incident.incidentId()))
                .thenReturn(Optional.of(incident));

        Path destination =
                tempDir.resolve("exported.json");

        RegressionFixture exported =
                exporter.export(
                        incident.incidentId(),
                        "export-test",
                        destination
                );

        assertTrue(Files.exists(destination));

        RegressionFixture restored =
                serializer.read(destination);

        assertEquals(exported, restored);
    }
}