package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.persistence.IncidentRepository;

import java.sql.SQLException;
import java.util.Objects;

public class ReplayService {

    private final IncidentRepository repository;

    private final HistoricalReplayEngine replayEngine;

    private final AnomalyComparator comparator;

    public ReplayService(
            IncidentRepository repository,
            HistoricalReplayEngine replayEngine,
            AnomalyComparator comparator) {

        this.repository =
                Objects.requireNonNull(repository);

        this.replayEngine =
                Objects.requireNonNull(replayEngine);

        this.comparator =
                Objects.requireNonNull(comparator);
    }

    public ReplayReport replay(
            ReplayRequest request)
            throws SQLException {

        Objects.requireNonNull(request);

        MarketIncident incident =
                repository.findById(
                        request.incidentId()
                ).orElseThrow(
                        () -> new IncidentNotFoundException(
                                request.incidentId()
                        )
                );

        ReplayResult result =
                replayEngine.replay(
                        incident,
                        request
                );

        AnomalyComparisonResult comparison =
                comparator.compare(result);

        return new ReplayReport(
                result,
                comparison
        );
    }
}