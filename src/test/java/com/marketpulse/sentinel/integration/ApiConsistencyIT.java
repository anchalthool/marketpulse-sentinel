package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.incident.MarketIncident;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.DocumentContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class ApiConsistencyIT
        extends BaseIncidentIntegrationTest {

    private static final String BASE = "/api/v1";

    private MarketIncident incident;

    @BeforeEach
    void prepareIncident() throws Exception {

        incident = persistIncident(
                ReplayTestFixtures.highLatencyIncident()
        );
    }

    // =========================================
    // Response helpers
    // =========================================

    private DocumentContext getResponse(String path)
            throws Exception {

        String response = mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.parse(response);
    }

    private DocumentContext getIncidentDetail()
            throws Exception {

        return getResponse(
                BASE + "/incidents/" +
                        incident.incidentId()
        );
    }

    private DocumentContext executeReplay()
            throws Exception {

        String response = mockMvc.perform(
                        post(BASE + "/incidents/" +
                                incident.incidentId() +
                                "/replay")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {"mode":"INSTANT"}
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.parse(response);
    }

    private Map<String, Object> getIncidentSummary()
            throws Exception {

        String response = mockMvc.perform(
                        get(BASE + "/incidents")
                                .param("symbol", "AAPL")
                                .param("limit", "100")
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<Map<String, Object>> incidents =
                JsonPath.read(
                        response,
                        "$.data.items"
                );

        return incidents.stream()
                .filter(item ->
                        incident.incidentId().toString()
                                .equals(item.get("incidentId"))
                )
                .findFirst()
                .orElseThrow();
    }

    // =========================================
    // Symbol and health consistency
    // =========================================

    @Test
    void shouldExposeSameSymbolsInHealthAndSymbolApis()
            throws Exception {

        DocumentContext symbols =
                getResponse(BASE + "/symbols");

        DocumentContext health =
                getResponse(BASE + "/health");

        List<String> configuredSymbols =
                symbols.read("$.data[*].symbol");

        List<String> healthSymbols =
                health.read("$.data[*].symbol");

        assertFalse(configuredSymbols.isEmpty());

        assertEquals(
                new HashSet<>(configuredSymbols),
                new HashSet<>(healthSymbols)
        );

        assertEquals(
                configuredSymbols.size(),
                healthSymbols.size()
        );
    }

    @Test
    void shouldReturnConsistentIndividualFeedHealth()
            throws Exception {

        DocumentContext health =
                getResponse(BASE + "/health");

        List<Map<String, Object>> healthEntries =
                health.read("$.data");

        assertFalse(healthEntries.isEmpty());

        for (Map<String, Object> entry : healthEntries) {

            String symbol =
                    (String) entry.get("symbol");

            DocumentContext individual =
                    getResponse(
                            BASE + "/health/" + symbol
                    );

            String individualHealth =
                    individual.read("$.data.health");

            assertEquals(
                    entry.get("health"),
                    individualHealth,
                    "Health mismatch for " + symbol
            );
        }
    }

    // =========================================
    // Incident listing and detail consistency
    // =========================================

    @Test
    void shouldReturnConsistentIncidentEventCount()
            throws Exception {

        Map<String, Object> summary =
                getIncidentSummary();

        DocumentContext detail =
                getIncidentDetail();

        Number summaryCount =
                (Number) summary.get("eventCount");

        Number detailCount =
                detail.read("$.data.eventCount");

        assertEquals(
                summaryCount.longValue(),
                detailCount.longValue()
        );

        List<?> events =
                detail.read("$.data.events");

        assertEquals(
                detailCount.longValue(),
                (long) events.size()
        );
    }

    @Test
    void shouldReturnConsistentIncidentStatus()
            throws Exception {

        Map<String, Object> summary =
                getIncidentSummary();

        DocumentContext detail =
                getIncidentDetail();

        String detailStatus =
                detail.read("$.data.status");

        assertEquals(
                summary.get("status"),
                detailStatus
        );

        assertEquals("COMPLETED", detailStatus);
    }

    // =========================================
    // Incident and replay consistency
    // =========================================

    @Test
    void shouldReturnConsistentReplayEventCount()
            throws Exception {

        DocumentContext detail =
                getIncidentDetail();

        DocumentContext replay =
                executeReplay();

        Number recordedEvents =
                detail.read("$.data.eventCount");

        Number replayEvents =
                replay.read("$.data.totalEvents");

        Number processedEvents =
                replay.read("$.data.processedEvents");

        Number failedEvents =
                replay.read("$.data.failedEvents");

        assertEquals(
                recordedEvents.longValue(),
                replayEvents.longValue()
        );

        assertEquals(
                replayEvents.longValue(),
                processedEvents.longValue()
                        + failedEvents.longValue()
        );
    }

    @Test
    void shouldReturnConsistentOriginalAnomalyType()
            throws Exception {

        DocumentContext detail =
                getIncidentDetail();

        DocumentContext replay =
                executeReplay();

        String incidentType =
                detail.read("$.data.trigger.type");

        String replayType =
                replay.read("$.data.originalTrigger.type");

        assertEquals(incidentType, replayType);

        assertEquals("HIGH_LATENCY", replayType);
    }

    @Test
    void shouldReturnConsistentOriginalAnomalySeverity()
            throws Exception {

        DocumentContext detail =
                getIncidentDetail();

        DocumentContext replay =
                executeReplay();

        String incidentSeverity =
                detail.read("$.data.trigger.severity");

        String replaySeverity =
                replay.read("$.data.originalTrigger.severity");

        assertEquals(
                incidentSeverity,
                replaySeverity
        );

        assertEquals("CRITICAL", replaySeverity);
    }

    @Test
    void shouldReturnConsistentMarketSymbol()
            throws Exception {

        DocumentContext detail =
                getIncidentDetail();

        DocumentContext replay =
                executeReplay();

        String incidentSymbol =
                detail.read("$.data.symbol");

        String replaySymbol =
                replay.read("$.data.symbol");

        String triggerSymbol =
                replay.read("$.data.originalTrigger.symbol");

        assertEquals(incidentSymbol, replaySymbol);

        assertEquals(replaySymbol, triggerSymbol);

        assertEquals("AAPL", replaySymbol);
    }
}