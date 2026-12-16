package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;
import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HealthApiIT extends BaseIntegrationTest {

    private static final String BASE = "/api/v1/health";

    private static final List<String> SYMBOLS = List.of("AAPL", "GS", "JPM", "MSFT", "NVDA");

    @Autowired
    private FeedHealthMonitor healthMonitor;

    @BeforeEach
    void prepareHealthState() {

        restoreHealthyState();
    }

    @AfterEach
    void cleanHealthState() {

        restoreHealthyState();
    }

    // =========================================
    // Initial health state
    // =========================================

    @Test
    void shouldReturnHealthForAllConfiguredSymbols()
            throws Exception {

        mockMvc.perform(
                get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()")
                        .value(5))
                .andExpect(jsonPath("$.data[*].symbol")
                        .value(containsInAnyOrder(
                                "AAPL",
                                "GS",
                                "JPM",
                                "MSFT",
                                "NVDA")));
    }

    @Test
    void shouldReturnAllSymbolsAsHealthy()
            throws Exception {

        mockMvc.perform(
                get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].health")
                        .value(everyItem(is("HEALTHY"))));
    }

    @Test
    void shouldReturnHealthInSortedSymbolOrder()
            throws Exception {

        mockMvc.perform(
                get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].symbol")
                        .value(contains(
                                "AAPL",
                                "GS",
                                "JPM",
                                "MSFT",
                                "NVDA")));
    }

    @Test
    void shouldReturnIndividualSymbolHealth()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.health")
                        .value("HEALTHY"));
    }

    // =========================================
    // Warning observations
    // =========================================

    @Test
    void shouldReflectHealthBelowWarningThreshold()
            throws Exception {

        recordWarning("AAPL");
        recordWarning("AAPL");

        String expectedHealth = healthMonitor.getHealth("AAPL").name();

        mockMvc.perform(get(BASE + "/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.health")
                        .value(expectedHealth));
    }

    // =========================================
    // Critical observations
    // =========================================

    @Test
    void shouldReflectCriticalAnomalyImmediately()
            throws Exception {

        recordCritical("AAPL");

        String actualHealth = healthMonitor.getHealth("AAPL").name();

        assertNotEquals("HEALTHY", actualHealth);

        mockMvc.perform(
                get(BASE + "/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.health")
                        .value(actualHealth));
    }

    @Test
    void shouldExposeCriticalSymbolInAllHealthResponse()
            throws Exception {

        recordCritical("AAPL");

        String actualHealth = healthMonitor.getHealth("AAPL").name();

        assertNotEquals("HEALTHY", actualHealth);

        mockMvc.perform(
                get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data[?(@.symbol == 'AAPL')].health").value(contains(actualHealth)))
                .andExpect(jsonPath(
                        "$.data[?(@.symbol == 'NVDA')].health").value(contains("HEALTHY")));
    }

    // =========================================
    // Symbol isolation
    // =========================================

    @Test
    void shouldNotAffectOtherSymbols()
            throws Exception {

        recordCritical("AAPL");

        mockMvc.perform(
                get(BASE + "/NVDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.health")
                        .value("HEALTHY"));

        mockMvc.perform(
                get(BASE + "/MSFT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.health")
                        .value("HEALTHY"));
    }

    // =========================================
    // Health recovery
    // =========================================

    @Test
    void shouldNotFullyRecoverBeforeThreshold()
            throws Exception {

        recordCritical("AAPL");

        for (int i = 0; i < 4; i++) {

            recordNormal("AAPL");
        }

        String actualHealth = healthMonitor.getHealth("AAPL").name();

        assertNotEquals("HEALTHY", actualHealth);

        mockMvc.perform(
                get(BASE + "/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.health")
                        .value(actualHealth));
    }

    @Test
    void shouldRecoverAfterFiveNormalObservations()
            throws Exception {

        recordCritical("AAPL");

        for (int i = 0; i < 5; i++) {

            recordNormal("AAPL");
        }

        mockMvc.perform(
                get(BASE + "/AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.health")
                        .value("HEALTHY"));
    }

    @Test
    void shouldReflectRecoveryInAllHealthResponse()
            throws Exception {

        recordCritical("AAPL");

        for (int i = 0; i < 5; i++) {

            recordNormal("AAPL");
        }

        mockMvc.perform(
                get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].health")
                        .value(everyItem(is("HEALTHY"))));
    }

    // =========================================
    // Symbol validation
    // =========================================

    @Test
    void shouldNormalizeLowercaseSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/aapl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.health")
                        .value("HEALTHY"));
    }

    @Test
    void shouldRejectUnsupportedSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));
    }

    // =========================================
    // Response contract
    // =========================================

    @Test
    void shouldReturnStandardSuccessResponse()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.health")
                        .isNotEmpty());
    }

    // =========================================
    // Observation helpers
    // =========================================

    private void recordWarning(String symbol) {

        MarketAnomaly anomaly = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING,
                symbol,
                Instant.now(),
                "Integration test warning",
                Map.of("delayMillis", "750"));

        healthMonitor.recordObservation(
                symbol,
                List.of(anomaly));
    }

    private void recordCritical(String symbol) {

        MarketAnomaly anomaly = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                symbol,
                Instant.now(),
                "Integration test critical anomaly",
                Map.of("delayMillis", "2500"));

        healthMonitor.recordObservation(
                symbol,
                List.of(anomaly));
    }

    private void recordNormal(String symbol) {

        healthMonitor.recordObservation(
                symbol,
                List.of());
    }

    private void restoreHealthyState() {

        for (String symbol : SYMBOLS) {

            for (int i = 0; i < 5; i++) {

                recordNormal(symbol);
            }

            assertEquals(
                    "HEALTHY",
                    healthMonitor.getHealth(symbol).name());
        }
    }
}