package com.marketpulse.sentinel.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class ApplicationSmokeIT extends BaseIntegrationTest {

    private static final String BASE = "/api/v1";

    // =========================================
    // Application health
    // =========================================

    @Test
    void shouldExposeActuatorHealth()
            throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("UP"));
    }

    // =========================================
    // Essential API endpoints
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "/symbols",
            "/trades/AAPL",
            "/analytics",
            "/health",
            "/health/AAPL",
            "/metrics",
            "/anomalies/summary",
            "/incidents"
    })
    void shouldExposeEssentialApiEndpoint(
            String endpoint
    ) throws Exception {

        mockMvc.perform(get(BASE + endpoint))
                .andExpect(status().isOk())

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))

                .andExpect(jsonPath("$.success")
                        .value(true))

                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty())

                .andExpect(jsonPath("$.data")
                        .exists());
    }

    // =========================================
    // Basic application functionality
    // =========================================

    @Test
    void shouldExposeConfiguredMarketSymbols()
            throws Exception {

        mockMvc.perform(get(BASE + "/symbols"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data")
                        .isNotEmpty());
    }

    @Test
    void shouldHandleInvalidRequestWithoutCrashing()
            throws Exception {

        mockMvc.perform(
                        get(BASE + "/trades/UNKNOWN")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));

        mockMvc.perform(get(BASE + "/symbols"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("UP"));
    }
}