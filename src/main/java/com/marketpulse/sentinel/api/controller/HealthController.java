package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;
import com.marketpulse.sentinel.api.dto.ApiResponse;
import com.marketpulse.sentinel.api.dto.FeedHealthResponse;
import com.marketpulse.sentinel.service.HealthService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.HEALTH)
public class HealthController {

    private final HealthService healthService;

    public HealthController(
            HealthService healthService
    ) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<
            ApiResponse<List<FeedHealthResponse>>
            > getAllHealth() {

        List<FeedHealthResponse> health =
                healthService.getAllHealth();

        return ResponseEntity.ok(
                ApiResponse.success(health)
        );
    }

    @GetMapping("/{symbol}")
    public ResponseEntity<
            ApiResponse<FeedHealthResponse>
            > getHealth(

            @PathVariable("symbol")
            String symbol

    ) {

        FeedHealthResponse health =
                healthService.getHealth(symbol);

        return ResponseEntity.ok(
                ApiResponse.success(health)
        );
    }
}