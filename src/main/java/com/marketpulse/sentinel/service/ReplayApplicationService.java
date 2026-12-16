package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.api.dto.ReplayResponse;

import com.marketpulse.sentinel.api.exception.IncidentNotCompletedException;

import com.marketpulse.sentinel.api.mapper.ReplayMapper;

import com.marketpulse.sentinel.incident.MarketIncident;

import com.marketpulse.sentinel.persistence.IncidentRepository;

import com.marketpulse.sentinel.replay.AnomalyComparator;
import com.marketpulse.sentinel.replay.AnomalyComparisonResult;
import com.marketpulse.sentinel.replay.HistoricalReplayEngine;
import com.marketpulse.sentinel.replay.IncidentNotFoundException;
import com.marketpulse.sentinel.replay.ReplayReport;
import com.marketpulse.sentinel.replay.ReplayRequest;
import com.marketpulse.sentinel.replay.ReplayResult;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.UUID;

@Service
public class ReplayApplicationService {

    private final ObjectProvider<IncidentRepository>
            repositoryProvider;

    private final ReplayRequestValidator requestValidator;

    private final ReplayExecutionGuard executionGuard;

    private final HistoricalReplayEngine replayEngine;

    private final AnomalyComparator anomalyComparator;

    public ReplayApplicationService(
            ObjectProvider<IncidentRepository> repositoryProvider,
            ReplayRequestValidator requestValidator,
            ReplayExecutionGuard executionGuard,
            HistoricalReplayEngine replayEngine,
            AnomalyComparator anomalyComparator
    ) {

        this.repositoryProvider = repositoryProvider;
        this.requestValidator = requestValidator;
        this.executionGuard = executionGuard;
        this.replayEngine = replayEngine;
        this.anomalyComparator = anomalyComparator;
    }

    public ReplayResponse replay(
            UUID incidentId,
            ReplayRequestDto requestDto
    ) throws SQLException {

        ReplayRequest request =
                requestValidator.validateAndConvert(
                        incidentId,
                        requestDto
                );

        executionGuard.acquire();

        try {

            IncidentRepository repository =
                    repositoryProvider.getObject();

            MarketIncident incident =
                    repository.findById(incidentId)
                            .orElseThrow(
                                    () -> new IncidentNotFoundException(
                                            incidentId
                                    )
                            );

            if (!incident.isCompleted()) {

                throw new IncidentNotCompletedException();
            }

            executionGuard.validateWorkload(
                    incident,
                    request
            );

            ReplayResult result =
                    replayEngine.replay(
                            incident,
                            request
                    );

            AnomalyComparisonResult comparison =
                    anomalyComparator.compare(result);

            ReplayReport report =
                    new ReplayReport(result, comparison);

            return ReplayMapper.toResponse(report);

        } finally {

            executionGuard.release();
        }
    }
}