package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.api.dto.AnalyticsResponse;
import com.marketpulse.sentinel.service.AnalyticsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

class AnalyticsControllerTest {

    private MockMvc mockMvc;

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {

        analyticsService =
                mock(AnalyticsService.class);

        AnalyticsController controller =
                new AnalyticsController(analyticsService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AnalyticsResponse createResponse(
            String symbol
    ) {

        Instant time =
                Instant.parse("2026-12-16T15:30:00Z");

        return new AnalyticsResponse(
                symbol,
                new BigDecimal("185.25"),
                150L,
                new BigDecimal("185.12"),
                new BigDecimal("184.98"),
                null,
                new BigDecimal("185.05"),
                new BigDecimal("15000"),
                0.00125,
                new BigDecimal("185.90"),
                new BigDecimal("184.20"),
                new BigDecimal("1.70"),
                time,
                time.plusMillis(25)
        );
    }

    @Test
    void shouldReturnAllAnalytics() throws Exception {

        when(analyticsService.getAllAnalytics())
                .thenReturn(List.of(
                        createResponse("AAPL"),
                        createResponse("NVDA")
                ));

        mockMvc.perform(
                        get("/api/v1/analytics")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data.length()").value(2)
                )
                .andExpect(
                        jsonPath("$.data[0].symbol")
                                .value("AAPL")
                )
                .andExpect(
                        jsonPath("$.data[1].symbol")
                                .value("NVDA")
                );

        verify(analyticsService).getAllAnalytics();
    }

    @Test
    void shouldReturnEmptyAnalytics() throws Exception {

        when(analyticsService.getAllAnalytics())
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/v1/analytics")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data").isArray()
                )
                .andExpect(
                        jsonPath("$.data").isEmpty()
                );
    }

    @Test
    void shouldReturnSingleStockAnalytics()
            throws Exception {

        when(analyticsService.getAnalytics("AAPL"))
                .thenReturn(
                        Optional.of(createResponse("AAPL"))
                );

        mockMvc.perform(
                        get("/api/v1/analytics/AAPL")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.data.symbol")
                                .value("AAPL")
                )
                .andExpect(
                        jsonPath("$.data.lastPrice")
                                .value(185.25)
                )
                .andExpect(
                        jsonPath("$.data.tradeCount")
                                .value(150)
                )
                .andExpect(
                        jsonPath("$.data.vwap")
                                .value(185.05)
                );
    }

    @Test
    void shouldReturnNotFoundForMissingSnapshot()
            throws Exception {

        when(analyticsService.getAnalytics("MSFT"))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                        get("/api/v1/analytics/MSFT")
                )
                .andExpect(status().isNotFound());

        verify(analyticsService)
                .getAnalytics("MSFT");
    }

    @Test
    void shouldPassLowercaseSymbolToService()
            throws Exception {

        when(analyticsService.getAnalytics("aapl"))
                .thenReturn(
                        Optional.of(createResponse("AAPL"))
                );

        mockMvc.perform(
                        get("/api/v1/analytics/aapl")
                )
                .andExpect(status().isOk());

        verify(analyticsService)
                .getAnalytics("aapl");
    }

    @Test
    void shouldPreserveUnavailableIndicator()
            throws Exception {

        when(analyticsService.getAnalytics("AAPL"))
                .thenReturn(
                        Optional.of(createResponse("AAPL"))
                );

        mockMvc.perform(
                        get("/api/v1/analytics/AAPL")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.data.sma200")
                                .hasJsonPath()
                )
                .andExpect(
                        jsonPath("$.data.sma200")
                                .value(
                                    org.hamcrest.Matchers.nullValue()
                                )
                );
    }

    @Test
    void shouldIncludeResponseTimestamp()
            throws Exception {

        when(analyticsService.getAllAnalytics())
                .thenReturn(List.of());

        mockMvc.perform(
                        get("/api/v1/analytics")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.timestamp").exists()
                );
    }
}