package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.service.ReplayExecutionGuard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.greaterThan;
import org.junit.jupiter.api.Timeout;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.marketpulse.sentinel.anomaly.AnomalyType;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import com.marketpulse.sentinel.service.ReplayExecutionGuard;

import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;
import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.AnomalyMetrics;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ReplayApiIT extends BaseIncidentIntegrationTest {

    private static final String BASE = "/api/v1/incidents";

    private MarketIncident incident;

    @Autowired
    private ReplayExecutionGuard replayExecutionGuard;
    @Autowired
    private AnalyticsRegistry analyticsRegistry;

    @Autowired
    private FeedHealthMonitor healthMonitor;

    @Autowired
    private MarketMetrics marketMetrics;

    @Autowired
    private AnomalyMetrics anomalyMetrics;

    // =========================================
    // Prepare replay fixture
    // =========================================

    @BeforeEach
    void prepareReplayIncident() throws Exception {

        incident = persistIncident(
                ReplayTestFixtures.highLatencyIncident());
    }

    // =========================================
    // Reusable HTTP request helper
    // =========================================

    private ResultActions executeReplay(
            UUID incidentId,
            String requestBody) throws Exception {

        return mockMvc.perform(
                post(BASE + "/" + incidentId + "/replay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody));
    }

    private ResultActions executeInstantReplay()
            throws Exception {

        return executeReplay(
                incident.incidentId(),
                """
                        {
                            "mode": "INSTANT"
                        }
                        """);
    }

    // =========================================
    // Successful replay execution
    // =========================================

    @Test
    void shouldExecuteInstantReplay()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.mode")
                        .value("INSTANT"));
    }

    @Test
    void shouldReturnReplayIdentity()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.replayId")
                        .isNotEmpty())
                .andExpect(jsonPath("$.data.incidentId")
                        .value(incident.incidentId().toString()))
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"));
    }

    @Test
    void shouldProcessAllRecordedEvents()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEvents")
                        .value(5))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(5))
                .andExpect(jsonPath("$.data.failedEvents")
                        .value(0));
    }

    @Test
    void shouldReturnFullSuccessRate()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.successRate")
                        .value(100.0));
    }

    @Test
    void shouldReturnExecutionTimestamps()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startedAt")
                        .isNotEmpty())
                .andExpect(jsonPath("$.data.completedAt")
                        .isNotEmpty());
    }

    @Test
    void shouldReturnExecutionDuration()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.executionDurationMillis")
                        .value(greaterThanOrEqualTo(0L), Long.class));
    }

    @Test
    void shouldReturnReplayThroughput()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventsPerSecond")
                        .value(greaterThanOrEqualTo(0.0), Double.class));
    }

    @Test
    void shouldReturnOriginalAnomaly()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalTrigger.anomalyId")
                        .value(incident.trigger()
                                .anomalyId().toString()))
                .andExpect(jsonPath("$.data.originalTrigger.type")
                        .value("HIGH_LATENCY"))
                .andExpect(jsonPath("$.data.originalTrigger.severity")
                        .value("CRITICAL"))
                .andExpect(jsonPath("$.data.originalTrigger.symbol")
                        .value("AAPL"));
    }
    // =========================================
    // Anomaly reproduction integration tests
    // =========================================

    @Test
    void shouldReproduceOriginalAnomaly()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced")
                        .value(true));
    }

    @Test
    void shouldDetectAnomaliesDuringReplay()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies.length()")
                        .value(greaterThan(0)));
    }

    @Test
    void shouldReproduceHighLatencyAnomaly()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies[*].anomaly.type")
                        .value(hasItem("HIGH_LATENCY")));
    }

    @Test
    void shouldReproduceCriticalLatencySeverity()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies" +
                                "[?(@.anomaly.type == 'HIGH_LATENCY'" +
                                " && @.anomaly.severity == 'CRITICAL')]" +
                                ".anomaly.severity")
                        .value(hasItem("CRITICAL")));
    }

    @Test
    void shouldIdentifyTriggeringEventSequence()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies" +
                                "[?(@.anomaly.type == 'HIGH_LATENCY')]" +
                                ".eventSequence")
                        .value(hasItem(3)));
    }

    @Test
    void shouldPreserveTriggeringEventTimestamp()
            throws Exception {

        String expectedTimestamp = incident.events()
                .get(2)
                .recordedAt()
                .toString();

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies" +
                                "[?(@.anomaly.type == 'HIGH_LATENCY')]" +
                                ".originalRecordedAt")
                        .value(hasItem(expectedTimestamp)));
    }

    @Test
    void shouldAssociateAnomalyWithCorrectSymbol()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies" +
                                "[?(@.anomaly.type == 'HIGH_LATENCY')]" +
                                ".anomaly.symbol")
                        .value(hasItem("AAPL")));
    }

    @Test
    void shouldReturnReproducedMatchLevel()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.matchLevel")
                        .isNotEmpty())
                .andExpect(jsonPath("$.data.matchLevel")
                        .value(not("NOT_REPRODUCED")));
    }

    @Test
    void shouldReturnComparisonDetails()
            throws Exception {

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.exactMatch")
                        .isBoolean())
                .andExpect(jsonPath("$.data.differences")
                        .isArray());
    }
    // =========================================
    // Replay modes and timing
    // =========================================

    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS)
    void shouldExecuteRealTimeReplay()
            throws Exception {

        executeReplay(
                incident.incidentId(),
                """
                        {
                            "mode": "REAL_TIME"
                        }
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode")
                        .value("REAL_TIME"))
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(5))
                .andExpect(jsonPath("$.data.failedEvents")
                        .value(0))
                .andExpect(jsonPath("$.data.executionDurationMillis")
                        .value(
                                greaterThanOrEqualTo(5900L),
                                Long.class));
    }

    @ParameterizedTest
    @ValueSource(doubles = { 2.0, 10.0, 100.0 })
    @Timeout(value = 15, unit = TimeUnit.SECONDS)
    void shouldExecuteAcceleratedReplay(double speed)
            throws Exception {

        String requestBody = """
                {
                    "mode": "ACCELERATED",
                    "speedMultiplier": %s
                }
                """.formatted(speed);

        executeReplay(
                incident.incidentId(),
                requestBody)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode")
                        .value("ACCELERATED"))
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.totalEvents")
                        .value(5))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(5))
                .andExpect(jsonPath("$.data.failedEvents")
                        .value(0));
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void shouldRespectAcceleratedReplayTiming()
            throws Exception {

        executeReplay(
                incident.incidentId(),
                """
                        {
                            "mode": "ACCELERATED",
                            "speedMultiplier": 10.0
                        }
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.executionDurationMillis")
                        .value(
                                greaterThanOrEqualTo(590L),
                                Long.class));
    }

    @Test
    void shouldReproduceAnomalyDuringAcceleratedReplay()
            throws Exception {

        executeReplay(
                incident.incidentId(),
                """
                        {
                            "mode": "ACCELERATED",
                            "speedMultiplier": 100.0
                        }
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.originalAnomalyReproduced")
                        .value(true))
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies" +
                                "[?(@.anomaly.type == 'HIGH_LATENCY')]" +
                                ".anomaly.severity")
                        .value(hasItem("CRITICAL")));
    }

    @Test
    void shouldNormalizeReplayMode()
            throws Exception {

        executeReplay(
                incident.incidentId(),
                """
                        {
                            "mode": "instant"
                        }
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode")
                        .value("INSTANT"))
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"));
    }
    // =========================================
    // Replay request validation
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
            """
                    {"mode":"UNKNOWN"}
                    """,
            """
                    {"mode":"INSTANT","speedMultiplier":2}
                    """,
            """
                    {"mode":"REAL_TIME","speedMultiplier":2}
                    """,
            """
                    {"mode":"ACCELERATED"}
                    """,
            """
                    {"mode":"ACCELERATED","speedMultiplier":1}
                    """,
            """
                    {"mode":"ACCELERATED","speedMultiplier":0.5}
                    """
    })
    void shouldRejectInvalidReplayConfiguration(
            String requestBody) throws Exception {

        executeReplay(
                incident.incidentId(),
                requestBody)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REPLAY_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
                    {}
                    """,
            """
                    {"mode":""}
                    """,
            """
                    {"mode":"   "}
                    """,
            """
                    {"mode":null}
                    """,
            """
                    {"mode":"ACCELERATED","speedMultiplier":0}
                    """,
            """
                    {"mode":"ACCELERATED","speedMultiplier":-1}
                    """,
            """
                    {"mode":"ACCELERATED","speedMultiplier":101}
                    """
    })
    void shouldRejectBeanValidationFailures(
            String requestBody) throws Exception {

        executeReplay(
                incident.incidentId(),
                requestBody)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode")
                        .value("VALIDATION_FAILED"));
    }

    @Test
    void shouldRejectMalformedReplayJson()
            throws Exception {

        executeReplay(
                incident.incidentId(),
                "{\"mode\":")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("MALFORMED_JSON"));
    }

    @Test
    void shouldRejectMissingRequestBody()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/" +
                        incident.incidentId() + "/replay")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("MALFORMED_JSON"));
    }

    @Test
    void shouldRejectMalformedIncidentId()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/invalid-uuid/replay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mode":"INSTANT"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldRejectUnsupportedContentType()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/" +
                        incident.incidentId() + "/replay")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("INSTANT"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void shouldReturnNotFoundForMissingIncident()
            throws Exception {

        executeReplay(
                UUID.randomUUID(),
                """
                        {"mode":"INSTANT"}
                        """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode")
                        .value("INCIDENT_NOT_FOUND"));
    }

    @Test
    void shouldRejectFailedIncidentReplay()
            throws Exception {

        MarketIncident failedIncident = persistIncident(
                IncidentTestFixtures.failedIncident(
                        "AAPL",
                        AnomalyType.HIGH_LATENCY,
                        Instant.parse("2099-01-05T16:00:00Z")));

        executeReplay(
                failedIncident.incidentId(),
                """
                        {"mode":"INSTANT"}
                        """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode")
                        .value("INCIDENT_NOT_COMPLETED"));
    }

    @Test
    void shouldAllowValidReplayAfterInvalidRequest()
            throws Exception {

        executeReplay(
                incident.incidentId(),
                """
                        {"mode":"UNKNOWN"}
                        """)
                .andExpect(status().isBadRequest());

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(5));
    }
    // =========================================
    // Execution guard integration tests
    // =========================================

    @Test
    void shouldRejectReplayWhenCapacityIsExhausted()
            throws Exception {

        replayExecutionGuard.acquire();

        try {

            replayExecutionGuard.acquire();

            try {

                executeInstantReplay()
                        .andExpect(status().isTooManyRequests())
                        .andExpect(jsonPath("$.errorCode")
                                .value("REPLAY_CAPACITY_EXCEEDED"));

            } finally {

                replayExecutionGuard.release();
            }

        } finally {

            replayExecutionGuard.release();
        }

        assertEquals(
                2,
                replayExecutionGuard.availablePermits());
    }

    @Test
    void shouldAllowReplayWhenPermitBecomesAvailable()
            throws Exception {

        replayExecutionGuard.acquire();

        try {

            replayExecutionGuard.acquire();

            try {

                executeInstantReplay()
                        .andExpect(status().isTooManyRequests());

            } finally {

                replayExecutionGuard.release();
            }

            executeInstantReplay()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status")
                            .value("COMPLETED"));

            assertEquals(
                    1,
                    replayExecutionGuard.availablePermits());

        } finally {

            replayExecutionGuard.release();
        }

        assertEquals(
                2,
                replayExecutionGuard.availablePermits());
    }

    @Test
    void shouldRejectExcessiveReplayDuration()
            throws Exception {

        MarketIncident longIncident = persistIncident(
                ReplayTestFixtures.longDurationIncident());

        executeReplay(
                longIncident.incidentId(),
                """
                        {
                            "mode": "REAL_TIME"
                        }
                        """)
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.errorCode")
                        .value("REPLAY_LIMIT_EXCEEDED"));
    }

    @Test
    void shouldAllowLongIncidentInInstantMode()
            throws Exception {

        MarketIncident longIncident = persistIncident(
                ReplayTestFixtures.longDurationIncident());

        executeReplay(
                longIncident.incidentId(),
                """
                        {
                            "mode": "INSTANT"
                        }
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(3));
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void shouldAllowAcceleratedReplayWithinDurationLimit()
            throws Exception {

        MarketIncident longIncident = persistIncident(
                ReplayTestFixtures.longDurationIncident());

        executeReplay(
                longIncident.incidentId(),
                """
                        {
                            "mode": "ACCELERATED",
                            "speedMultiplier": 100.0
                        }
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(3));
    }

    @Test
    void shouldReleasePermitAfterSuccessfulReplay()
            throws Exception {

        int initialPermits = replayExecutionGuard.availablePermits();

        executeInstantReplay()
                .andExpect(status().isOk());

        assertEquals(
                initialPermits,
                replayExecutionGuard.availablePermits());
    }

    @Test
    void shouldReleasePermitAfterMissingIncident()
            throws Exception {

        int initialPermits = replayExecutionGuard.availablePermits();

        executeReplay(
                UUID.randomUUID(),
                """
                        {"mode":"INSTANT"}
                        """)
                .andExpect(status().isNotFound());

        assertEquals(
                initialPermits,
                replayExecutionGuard.availablePermits());
    }

    @Test
    void shouldReleasePermitAfterWorkloadRejection()
            throws Exception {

        MarketIncident longIncident = persistIncident(
                ReplayTestFixtures.longDurationIncident());

        int initialPermits = replayExecutionGuard.availablePermits();

        executeReplay(
                longIncident.incidentId(),
                """
                        {"mode":"REAL_TIME"}
                        """)
                .andExpect(status().is(422));

        assertEquals(
                initialPermits,
                replayExecutionGuard.availablePermits());
    }
        // =========================================
    // Replay state isolation
    // =========================================

    @Test
    void shouldNotModifyLiveAnalytics()
            throws Exception {

        var before = analyticsRegistry.getAllSnapshots();

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"));

        assertEquals(
                before,
                analyticsRegistry.getAllSnapshots()
        );
    }

    @Test
    void shouldNotModifyLiveFeedHealth()
            throws Exception {

        var before = healthMonitor.getHealth("AAPL");

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced")
                        .value(true));

        assertEquals(
                before,
                healthMonitor.getHealth("AAPL")
        );
    }

    @Test
    void shouldNotModifyLiveMarketMetrics()
            throws Exception {

        long received = marketMetrics.getReceived();
        long published = marketMetrics.getPublished();
        long processed = marketMetrics.getProcessed();
        long rejected = marketMetrics.getRejected();
        long failed = marketMetrics.getFailed();

        executeInstantReplay()
                .andExpect(status().isOk());

        assertEquals(
                received,
                marketMetrics.getReceived()
        );

        assertEquals(
                published,
                marketMetrics.getPublished()
        );

        assertEquals(
                processed,
                marketMetrics.getProcessed()
        );

        assertEquals(
                rejected,
                marketMetrics.getRejected()
        );

        assertEquals(
                failed,
                marketMetrics.getFailed()
        );
    }

    @Test
    void shouldNotModifyLiveAnomalyMetrics()
            throws Exception {

        long total = anomalyMetrics.getTotal();

        long critical = anomalyMetrics.getCritical();

        long latency = anomalyMetrics.getCount(
                AnomalyType.HIGH_LATENCY
        );

        executeInstantReplay()
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced")
                        .value(true));

        assertEquals(
                total,
                anomalyMetrics.getTotal()
        );

        assertEquals(
                critical,
                anomalyMetrics.getCritical()
        );

        assertEquals(
                latency,
                anomalyMetrics.getCount(
                        AnomalyType.HIGH_LATENCY
                )
        );
    }    // =========================================
    // Replay repeatability
    // =========================================

    @Test
    void shouldGenerateUniqueReplayIds()
            throws Exception {

        var first = executeInstantReplay()
                .andExpect(status().isOk())
                .andReturn();

        var second = executeInstantReplay()
                .andExpect(status().isOk())
                .andReturn();

        String firstId =
                com.jayway.jsonpath.JsonPath.read(
                        first.getResponse()
                                .getContentAsString(),
                        "$.data.replayId"
                );

        String secondId =
                com.jayway.jsonpath.JsonPath.read(
                        second.getResponse()
                                .getContentAsString(),
                        "$.data.replayId"
                );

        assertNotEquals(firstId, secondId);
    }

    @Test
    void shouldProduceConsistentReplayResults()
            throws Exception {

        String first = executeInstantReplay()
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String second = executeInstantReplay()
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var firstResult =
                com.jayway.jsonpath.JsonPath.parse(first);

        var secondResult =
                com.jayway.jsonpath.JsonPath.parse(second);

        String[] stableFields = {
                "$.data.status",
                "$.data.totalEvents",
                "$.data.processedEvents",
                "$.data.failedEvents",
                "$.data.originalAnomalyReproduced",
                "$.data.exactMatch",
                "$.data.matchLevel",
                "$.data.detectedAnomalies[*].eventSequence",
                "$.data.detectedAnomalies[*].anomaly.type",
                "$.data.detectedAnomalies[*].anomaly.severity",
                "$.data.detectedAnomalies[*].anomaly.symbol"
        };

        for (String field : stableFields) {

            Object firstValue = firstResult.read(field);

            Object secondValue = secondResult.read(field);

            assertEquals(
                    firstValue,
                    secondValue,
                    "Replay result differs for " + field
            );
        }
    }

    @Test
    void shouldNotTreatRepeatedReplayEventsAsDuplicates()
            throws Exception {

        for (int attempt = 0; attempt < 3; attempt++) {

            executeInstantReplay()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status")
                            .value("COMPLETED"))
                    .andExpect(jsonPath("$.data.processedEvents")
                            .value(5))
                    .andExpect(jsonPath("$.data.failedEvents")
                            .value(0))
                    .andExpect(jsonPath(
                            "$.data.detectedAnomalies[*].anomaly.type")
                            .value(not(hasItem("DUPLICATE_TRADE"))));
        }
    }

    @Test
    void shouldPreservePersistedIncidentAfterReplay()
            throws Exception {

        MarketIncident before = incidentRepository
                .findById(incident.incidentId())
                .orElseThrow();

        executeInstantReplay()
                .andExpect(status().isOk());

        MarketIncident after = incidentRepository
                .findById(incident.incidentId())
                .orElseThrow();

        assertEquals(before, after);
    }
}