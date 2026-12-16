package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.anomaly.AnomalyType;

import com.marketpulse.sentinel.persistence.IncidentRepository;

import com.marketpulse.sentinel.api.dto.IncidentSummaryResponse;
import com.marketpulse.sentinel.api.dto.IncidentDetailResponse;
import com.marketpulse.sentinel.api.exception.InvalidRequestException;
import com.marketpulse.sentinel.api.dto.ListResponse;

import com.marketpulse.sentinel.api.mapper.IncidentMapper;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class IncidentService {

    public static final int DEFAULT_LIMIT = 20;

    public static final int MAX_LIMIT = 100;

    private final ObjectProvider<IncidentRepository>
            repositoryProvider;

    private final SymbolService symbolService;

    public IncidentService(
            ObjectProvider<IncidentRepository> repositoryProvider,
            SymbolService symbolService
    ) {

        this.repositoryProvider = repositoryProvider;

        this.symbolService = symbolService;
    }

    public ListResponse<IncidentSummaryResponse>
            getLatestIncidents(int limit)
            throws SQLException {

        validateLimit(limit);

        List<IncidentSummaryResponse> incidents =
                repositoryProvider.getObject()
                        .findLatest(limit)
                        .stream()
                        .map(IncidentMapper::toSummary)
                        .toList();

        return ListResponse.of(incidents, limit);
    }

    public Optional<IncidentDetailResponse> getIncident(
            UUID incidentId
    ) throws SQLException {

        if (incidentId == null) {

            throw new InvalidRequestException(
                    "Incident ID must not be null"
            );
        }

        return repositoryProvider.getObject()
                .findById(incidentId)
                .map(IncidentMapper::toDetail);
    }

    public ListResponse<IncidentSummaryResponse>
            getIncidentsBySymbol(
                    String symbol,
                    int limit
            ) throws SQLException {

        validateLimit(limit);

        String normalizedSymbol =
                symbolService.requireSupported(symbol);

        List<IncidentSummaryResponse> incidents =
                repositoryProvider.getObject()
                        .findBySymbol(normalizedSymbol, limit)
                        .stream()
                        .map(IncidentMapper::toSummary)
                        .toList();

        return ListResponse.of(incidents, limit);
    }

    public ListResponse<IncidentSummaryResponse>
            getIncidentsByAnomalyType(
                    String anomalyType,
                    int limit
            ) throws SQLException {

        validateLimit(limit);

        AnomalyType type =
                parseAnomalyType(anomalyType);

        List<IncidentSummaryResponse> incidents =
                repositoryProvider.getObject()
                        .findByAnomalyType(type, limit)
                        .stream()
                        .map(IncidentMapper::toSummary)
                        .toList();

        return ListResponse.of(incidents, limit);
    }

    private AnomalyType parseAnomalyType(
            String anomalyType
    ) {

        if (anomalyType == null || anomalyType.isBlank()) {

            throw new InvalidRequestException(
                    "Anomaly type must not be empty"
            );
        }

        String normalizedType = anomalyType
                .trim()
                .toUpperCase(Locale.ROOT);

        try {

            return AnomalyType.valueOf(normalizedType);

        } catch (IllegalArgumentException exception) {

            InvalidRequestException invalidType = new InvalidRequestException(
                    "Unsupported anomaly type: " + normalizedType
            );
            invalidType.initCause(exception);
            throw invalidType;
        }
    }

    private void validateLimit(int limit) {

        if (limit < 1 || limit > MAX_LIMIT) {

            throw new InvalidRequestException(
                    "Incident limit must be between 1 and "
                            + MAX_LIMIT
            );
        }
    }
}