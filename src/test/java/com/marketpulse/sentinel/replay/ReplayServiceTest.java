package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.persistence.IncidentRepository;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class ReplayServiceTest {

    private final IncidentRepository repository =
            mock(IncidentRepository.class);

    private final MarketIncident incident = sample();

    private final ReplayRequest request =
            ReplayRequest.instant(incident.incidentId());

    private final ReplayService service =
            new ReplayService(
                    repository,
                    new HistoricalReplayEngine(),
                    new AnomalyComparator()
            );

    @Test
    void loadsIncident() throws SQLException {

        when(repository.findById(incident.incidentId()))
                .thenReturn(Optional.of(incident));

        assertTrue(service.replay(request).isSuccessful());

        verify(repository).findById(incident.incidentId());
    }

    @Test
    void missingIncident() throws SQLException {

        when(repository.findById(incident.incidentId()))
                .thenReturn(Optional.empty());

        assertThrows(
                IncidentNotFoundException.class,
                () -> service.replay(request)
        );
    }

    @Test
    void propagatesSqlError() throws SQLException {

        when(repository.findById(incident.incidentId()))
                .thenThrow(new SQLException("offline"));

        assertThrows(
                SQLException.class,
                () -> service.replay(request)
        );
    }

    @Test
    void rejectsNullRequest() {

        assertThrows(
                NullPointerException.class,
                () -> service.replay(null)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void returnsComparison() throws SQLException {

        when(repository.findById(incident.incidentId()))
                .thenReturn(Optional.of(incident));

        ReplayReport report = service.replay(request);

        assertEquals(
                incident.trigger(),
                report.comparison().originalAnomaly()
        );
    }

    @Test
    void doesNotWriteToRepository() throws SQLException {

        when(repository.findById(incident.incidentId()))
                .thenReturn(Optional.of(incident));

        service.replay(request);

        verify(repository).findById(incident.incidentId());

        verifyNoMoreInteractions(repository);
    }
}