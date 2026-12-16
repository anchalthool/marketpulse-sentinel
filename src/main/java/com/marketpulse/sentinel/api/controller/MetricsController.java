package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;
import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.MetricsResponse;
import com.marketpulse.sentinel.service.MetricsService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.METRICS)
public class MetricsController {

    private final MetricsService metricsService;

    public MetricsController(
            MetricsService metricsService
    ) {
        this.metricsService = metricsService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<MetricsResponse>>
            getMetrics() {

        MetricsResponse metrics =
                metricsService.getMetrics();

        return ResponseEntity.ok(
                ApiResponse.success(metrics)
        );
    }
}