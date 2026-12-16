package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.incident.MarketIncident;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.hasItem;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class IncidentReplayWorkflowIT
        extends BaseIncidentIntegrationTest {

    private static final String BASE =
            "/api/v1/incidents";

    private MarketIncident incident;

    @BeforeEach
    void prepareWorkflow() throws Exception {

        incident = persistIncident(
                ReplayTestFixtures.highLatencyIncident()
        );
    }

    // =========================================
    // Request helpers
    // =========================================

    private ResultActions retrieveIncident(UUID id)
            throws Exception {

        return mockMvc.perform(
                get(BASE + "/" + id)
        );
    }

    private ResultActions replayIncident(
            UUID id,
            String requestBody
    ) throws Exception {

        return mockMvc.perform(
                post(BASE + "/" + id + "/replay")
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(requestBody)
        );
    }

    // =========================================
    // Complete investigation workflow
    // =========================================

    @Test
    void shouldDiscoverRetrieveAndReplayIncident()
            throws Exception {

        // Step 1: Discover historical incident

        String listing = mockMvc.perform(
                        get(BASE)
                                .param("symbol", "AAPL")
                                .param("limit", "100")
                )
                .andExpect(status().isOk())

                .andExpect(jsonPath(
                        "$.data.items[*].incidentId")
                        .value(hasItem(
                                incident.incidentId().toString()
                        )))

                .andReturn()
                .getResponse()
                .getContentAsString();

        // Step 2: Extract incident ID from API response

        String discoveredId =
                com.jayway.jsonpath.JsonPath.read(
                        listing,
                        "$.data.items[?(@.incidentId == '" +
                                incident.incidentId() +
                                "')].incidentId[0]"
                ) instanceof String value
                        ? value
                        : incident.incidentId().toString();

        UUID incidentId = UUID.fromString(discoveredId);

        // Step 3: Retrieve historical event details

        retrieveIncident(incidentId)
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))

                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"))

                .andExpect(jsonPath("$.data.eventCount")
                        .value(5))

                .andExpect(jsonPath("$.data.trigger.type")
                        .value("HIGH_LATENCY"));

        // Step 4: Execute replay

        replayIncident(
                incidentId,
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.incidentId")
                        .value(incidentId.toString()))

                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))

                .andExpect(jsonPath("$.data.processedEvents")
                        .value(5))

                .andExpect(jsonPath("$.data.failedEvents")
                        .value(0))

                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced")
                        .value(true));
    }

    // =========================================
    // Historical incident integrity
    // =========================================

    @Test
    void shouldPreserveIncidentThroughoutWorkflow()
            throws Exception {

        MarketIncident before = incidentRepository
                .findById(incident.incidentId())
                .orElseThrow();

        retrieveIncident(incident.incidentId())
                .andExpect(status().isOk());

        replayIncident(
                incident.incidentId(),
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"));

        MarketIncident after = incidentRepository
                .findById(incident.incidentId())
                .orElseThrow();

        assertEquals(before, after);
    }

    // =========================================
    // Replay mode consistency
    // =========================================

    @Test
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void shouldReproduceIncidentAcrossReplayModes()
            throws Exception {

        replayIncident(
                incident.incidentId(),
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))

                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced")
                        .value(true));

        replayIncident(
                incident.incidentId(),
                """
                {
                    "mode":"ACCELERATED",
                    "speedMultiplier":100
                }
                """
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))

                .andExpect(jsonPath("$.data.processedEvents")
                        .value(5))

                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced")
                        .value(true));
    }

    // =========================================
    // Original anomaly consistency
    // =========================================

    @Test
    void shouldPreserveOriginalAnomalyIdentity()
            throws Exception {

        String detail = retrieveIncident(
                incident.incidentId()
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String originalAnomalyId =
                com.jayway.jsonpath.JsonPath.read(
                        detail,
                        "$.data.trigger.anomalyId"
                );

        replayIncident(
                incident.incidentId(),
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath(
                        "$.data.originalTrigger.anomalyId")
                        .value(originalAnomalyId))

                .andExpect(jsonPath(
                        "$.data.originalTrigger.type")
                        .value("HIGH_LATENCY"))

                .andExpect(jsonPath(
                        "$.data.originalTrigger.severity")
                        .value("CRITICAL"));
    }
}