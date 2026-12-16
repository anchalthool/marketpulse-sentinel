package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.service.ReplayExecutionGuard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class FailureRecoveryWorkflowIT
        extends BaseIncidentIntegrationTest {

    private static final String BASE = "/api/v1";

    @Autowired
    private ReplayExecutionGuard replayExecutionGuard;

    private MarketIncident incident;

    @BeforeEach
    void prepareIncident() throws Exception {

        incident = persistIncident(
                ReplayTestFixtures.highLatencyIncident()
        );
    }

    // =========================================
    // Request helpers
    // =========================================

    private ResultActions replay(
            UUID incidentId,
            String requestBody
    ) throws Exception {

        return mockMvc.perform(
                post(BASE + "/incidents/" +
                        incidentId + "/replay")
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(requestBody)
        );
    }

    private void assertSuccessfulReplay()
            throws Exception {

        replay(
                incident.incidentId(),
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isOk())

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
    // Invalid request recovery
    // =========================================

    @Test
    void shouldRecoverAfterInvalidReplayRequest()
            throws Exception {

        int permitsBefore =
                replayExecutionGuard.availablePermits();

        replay(
                incident.incidentId(),
                """
                {"mode":"UNKNOWN"}
                """
        )
                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REPLAY_REQUEST"));

        assertSuccessfulReplay();

        assertEquals(
                permitsBefore,
                replayExecutionGuard.availablePermits()
        );
    }

    @Test
    void shouldRecoverAfterMalformedJson()
            throws Exception {

        replay(
                incident.incidentId(),
                "{\"mode\":"
        )
                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.errorCode")
                        .value("MALFORMED_JSON"));

        assertSuccessfulReplay();
    }

    // =========================================
    // Missing incident recovery
    // =========================================

    @Test
    void shouldRecoverAfterMissingIncident()
            throws Exception {

        int permitsBefore =
                replayExecutionGuard.availablePermits();

        replay(
                UUID.randomUUID(),
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isNotFound())

                .andExpect(jsonPath("$.errorCode")
                        .value("INCIDENT_NOT_FOUND"));

        mockMvc.perform(
                        get(BASE + "/incidents/" +
                                incident.incidentId())
                )
                .andExpect(status().isOk());

        assertSuccessfulReplay();

        assertEquals(
                permitsBefore,
                replayExecutionGuard.availablePermits()
        );
    }

    // =========================================
    // Workload rejection recovery
    // =========================================

    @Test
    void shouldRecoverAfterReplayDurationRejection()
            throws Exception {

        MarketIncident longIncident = persistIncident(
                ReplayTestFixtures.longDurationIncident()
        );

        int permitsBefore =
                replayExecutionGuard.availablePermits();

        replay(
                longIncident.incidentId(),
                """
                {"mode":"REAL_TIME"}
                """
        )
                .andExpect(status().is(422))

                .andExpect(jsonPath("$.errorCode")
                        .value("REPLAY_LIMIT_EXCEEDED"));

        assertEquals(
                permitsBefore,
                replayExecutionGuard.availablePermits()
        );

        replay(
                longIncident.incidentId(),
                """
                {"mode":"INSTANT"}
                """
        )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))

                .andExpect(jsonPath("$.data.processedEvents")
                        .value(3));

        assertEquals(
                permitsBefore,
                replayExecutionGuard.availablePermits()
        );
    }

    // =========================================
    // Replay capacity recovery
    // =========================================

    @Test
    void shouldRecoverAfterReplayCapacityExhaustion()
            throws Exception {

        assertEquals(
                2,
                replayExecutionGuard.availablePermits()
        );

        replayExecutionGuard.acquire();

        try {

            replayExecutionGuard.acquire();

            try {

                assertEquals(
                        0,
                        replayExecutionGuard.availablePermits()
                );

                replay(
                        incident.incidentId(),
                        """
                        {"mode":"INSTANT"}
                        """
                )
                        .andExpect(status().is(429))

                        .andExpect(jsonPath("$.errorCode")
                                .value(
                                        "REPLAY_CAPACITY_EXCEEDED"
                                ));

                assertEquals(
                        0,
                        replayExecutionGuard.availablePermits()
                );

            } finally {

                replayExecutionGuard.release();
            }

            // One permit is now available.

            assertSuccessfulReplay();

            assertEquals(
                    1,
                    replayExecutionGuard.availablePermits()
            );

        } finally {

            replayExecutionGuard.release();
        }

        assertEquals(
                2,
                replayExecutionGuard.availablePermits()
        );
    }

    // =========================================
    // Cross-endpoint recovery
    // =========================================

    @Test
    void shouldKeepOtherEndpointsAvailableAfterFailure()
            throws Exception {

        mockMvc.perform(
                        get(BASE + "/trades/UNKNOWN")
                )
                .andExpect(status().isBadRequest())

                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));

        String[] endpoints = {
                "/symbols",
                "/trades/AAPL",
                "/analytics",
                "/health",
                "/metrics",
                "/anomalies/summary",
                "/incidents"
        };

        for (String endpoint : endpoints) {

            mockMvc.perform(get(BASE + endpoint))
                    .andExpect(status().isOk())

                    .andExpect(jsonPath("$.success")
                            .value(true));
        }

        assertSuccessfulReplay();

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.status")
                        .value("UP"));
    }
}