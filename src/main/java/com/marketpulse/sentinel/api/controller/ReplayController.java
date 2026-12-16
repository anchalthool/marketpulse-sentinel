package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;
import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.api.dto.ReplayResponse;

import com.marketpulse.sentinel.service.ReplayApplicationService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.INCIDENTS)
public class ReplayController {

    private final ReplayApplicationService replayService;

    public ReplayController(
            ReplayApplicationService replayService
    ) {
        this.replayService = replayService;
    }

    @PostMapping(
            value = "/{incidentId}/replay",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiResponse<ReplayResponse>> replay(

            @PathVariable("incidentId")
            UUID incidentId,

            @Valid
            @RequestBody
            ReplayRequestDto request

    ) throws SQLException {

        ReplayResponse response =
                replayService.replay(
                        incidentId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}