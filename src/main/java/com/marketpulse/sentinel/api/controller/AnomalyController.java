package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;
import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.AnomalySummaryResponse;
import com.marketpulse.sentinel.service.AnomalyService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.ANOMALIES)
public class AnomalyController {

    private final AnomalyService anomalyService;

    public AnomalyController(
            AnomalyService anomalyService
    ) {
        this.anomalyService = anomalyService;
    }

    @GetMapping("/summary")
    public ResponseEntity<
            ApiResponse<AnomalySummaryResponse>
            > getSummary() {

        AnomalySummaryResponse summary =
                anomalyService.getSummary();

        return ResponseEntity.ok(
                ApiResponse.success(summary)
        );
    }
}