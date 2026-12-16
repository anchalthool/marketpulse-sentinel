package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.ApiPaths;

import com.marketpulse.sentinel.api.dto.AnalyticsResponse;
import com.marketpulse.sentinel.api.dto.ApiResponse;

import com.marketpulse.sentinel.api.exception.AnalyticsNotFoundException;

import com.marketpulse.sentinel.service.AnalyticsService;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.ANALYTICS)
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(
            AnalyticsService analyticsService
    ) {

        this.analyticsService = analyticsService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AnalyticsResponse>>>
    getAllAnalytics() {

        return ResponseEntity.ok(
                ApiResponse.success(
                        analyticsService.getAllAnalytics()
                )
        );
    }

    @GetMapping("/{symbol}")
    public ResponseEntity<ApiResponse<AnalyticsResponse>>
    getAnalytics(
            @PathVariable("symbol") String symbol
    ) {

        AnalyticsResponse analytics =
                analyticsService.getAnalytics(symbol)
                        .orElseThrow(
                                AnalyticsNotFoundException::new
                        );

        return ResponseEntity.ok(
                ApiResponse.success(analytics)
        );
    }
}