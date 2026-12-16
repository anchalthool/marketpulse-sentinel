package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;

import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.IncidentDetailResponse;
import com.marketpulse.sentinel.api.dto.IncidentSummaryResponse;
import com.marketpulse.sentinel.api.dto.ListResponse;

import com.marketpulse.sentinel.api.exception.InvalidRequestException;

import com.marketpulse.sentinel.replay.IncidentNotFoundException;

import com.marketpulse.sentinel.service.IncidentService;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.INCIDENTS)
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(
            IncidentService incidentService
    ) {

        this.incidentService = incidentService;
    }

    @GetMapping
    public ResponseEntity<
            ApiResponse<ListResponse<IncidentSummaryResponse>>>
    getIncidents(

            @RequestParam(
                    name = "limit",
                    defaultValue = "" + IncidentService.DEFAULT_LIMIT
            ) int limit,

            @RequestParam(
                    name = "symbol",
                    required = false
            ) String symbol,

            @RequestParam(
                    name = "anomalyType",
                    required = false
            ) String anomalyType

    ) throws SQLException {

        if (symbol != null && anomalyType != null) {

            throw new InvalidRequestException(
                    "Specify either symbol or anomalyType, not both"
            );
        }

        ListResponse<IncidentSummaryResponse> incidents;

        if (symbol != null) {

            incidents =
                    incidentService.getIncidentsBySymbol(
                            symbol,
                            limit
                    );

        } else if (anomalyType != null) {

            incidents =
                    incidentService.getIncidentsByAnomalyType(
                            anomalyType,
                            limit
                    );

        } else {

            incidents =
                    incidentService.getLatestIncidents(limit);
        }

        return ResponseEntity.ok(
                ApiResponse.success(incidents)
        );
    }

    @GetMapping("/{incidentId}")
    public ResponseEntity<ApiResponse<IncidentDetailResponse>>
    getIncident(
            @PathVariable("incidentId") UUID incidentId
    ) throws SQLException {

        IncidentDetailResponse incident =
                incidentService.getIncident(incidentId)
                        .orElseThrow(
                                () -> new IncidentNotFoundException(
                                        incidentId
                                )
                        );

        return ResponseEntity.ok(
                ApiResponse.success(incident)
        );
    }
}