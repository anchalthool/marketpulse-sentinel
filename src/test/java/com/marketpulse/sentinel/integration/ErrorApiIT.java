package com.marketpulse.sentinel.integration;

import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.http.HttpHeaders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import static org.hamcrest.Matchers.containsString;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;

class ErrorApiIT extends BaseIntegrationTest {

    private static final String BASE = "/api/v1";
    @Autowired
    private AnalyticsRegistry analyticsRegistry;

    // =========================================
    // Reusable error contract assertion
    // =========================================

    private ResultActions assertProblem(
            ResultActions result,
            int expectedStatus,
            String expectedErrorCode,
            String expectedInstance) throws Exception {

        return result
                .andExpect(status().is(expectedStatus))

                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))

                .andExpect(jsonPath("$.type")
                        .isNotEmpty())

                .andExpect(jsonPath("$.title")
                        .isNotEmpty())

                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))

                .andExpect(jsonPath("$.detail")
                        .isNotEmpty())

                .andExpect(jsonPath("$.instance")
                        .value(expectedInstance))

                .andExpect(jsonPath("$.errorCode")
                        .value(expectedErrorCode))

                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty())

                .andExpect(jsonPath("$.stackTrace")
                        .doesNotExist())

                .andExpect(jsonPath("$.exception")
                        .doesNotExist());
    }

    // =========================================
    // Initial error contract tests
    // =========================================

    @Test
    void shouldReturnStandardTradeError()
            throws Exception {

        String path = BASE + "/trades/UNKNOWN";

        assertProblem(
                mockMvc.perform(get(path)),
                400,
                "UNSUPPORTED_SYMBOL",
                path);
    }

    @Test
    void shouldReturnStandardAnalyticsError()
            throws Exception {

        String path = BASE + "/analytics/UNKNOWN";

        assertProblem(
                mockMvc.perform(get(path)),
                400,
                "UNSUPPORTED_SYMBOL",
                path);
    }

    @Test
    void shouldReturnStandardHealthError()
            throws Exception {

        String path = BASE + "/health/UNKNOWN";

        assertProblem(
                mockMvc.perform(get(path)),
                400,
                "UNSUPPORTED_SYMBOL",
                path);
    }

    @Test
    void shouldReturnValidErrorTimestamp()
            throws Exception {

        String path = BASE + "/trades/UNKNOWN";

        String response = assertProblem(
                mockMvc.perform(get(path)),
                400,
                "UNSUPPORTED_SYMBOL",
                path)
                .andReturn()
                .getResponse()
                .getContentAsString();

        String timestamp = com.jayway.jsonpath.JsonPath.read(
                response,
                "$.timestamp");

        assertDoesNotThrow(
                () -> Instant.parse(timestamp));
    }
    // =========================================
    // Cross-controller validation tests
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "0", "-1", "1001", "abc"
    })
    void shouldReturnStandardTradeLimitError(
            String limit) throws Exception {

        String path = BASE + "/trades/AAPL";

        assertProblem(
                mockMvc.perform(
                        get(path).param("limit", limit)),
                400,
                "INVALID_REQUEST",
                path);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "0", "-1", "101", "abc"
    })
    void shouldReturnStandardIncidentLimitError(
            String limit) throws Exception {

        String path = BASE + "/incidents";

        assertProblem(
                mockMvc.perform(
                        get(path).param("limit", limit)),
                400,
                "INVALID_REQUEST",
                path);
    }

    @Test
    void shouldReturnStandardAnomalyTypeError()
            throws Exception {

        String path = BASE + "/incidents";

        assertProblem(
                mockMvc.perform(
                        get(path)
                                .param("anomalyType", "UNKNOWN")),
                400,
                "INVALID_REQUEST",
                path);
    }

    @Test
    void shouldReturnStandardConflictingFilterError()
            throws Exception {

        String path = BASE + "/incidents";

        assertProblem(
                mockMvc.perform(
                        get(path)
                                .param("symbol", "AAPL")
                                .param("anomalyType", "HIGH_LATENCY")),
                400,
                "INVALID_REQUEST",
                path);
    }

    @Test
    void shouldReturnStandardMalformedUuidError()
            throws Exception {

        String path = BASE + "/incidents/invalid-uuid";

        assertProblem(
                mockMvc.perform(get(path)),
                400,
                "INVALID_REQUEST",
                path);
    }

    @Test
    void shouldReturnStandardMissingIncidentError()
            throws Exception {

        String path = BASE + "/incidents/" + UUID.randomUUID();

        assertProblem(
                mockMvc.perform(get(path)),
                404,
                "INCIDENT_NOT_FOUND",
                path);
    }

    @Test
    void shouldReturnStandardMissingAnalyticsError()
            throws Exception {

        assertTrue(
                analyticsRegistry.getSnapshot("AAPL").isEmpty(),
                "Expected no live analytics for AAPL");

        String path = BASE + "/analytics/AAPL";

        assertProblem(
                mockMvc.perform(get(path)),
                404,
                "ANALYTICS_NOT_FOUND",
                path);
    }

    @Test
    void shouldReturnStandardReplayValidationError()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "mode": "UNKNOWN"
                                        }
                                        """)),
                400,
                "INVALID_REPLAY_REQUEST",
                path);
    }

    @Test
    void shouldReturnStandardMissingReplayIncidentError()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "mode": "INSTANT"
                                        }
                                        """)),
                404,
                "INCIDENT_NOT_FOUND",
                path);
    }
    // =========================================
    // HTTP method validation
    // =========================================

    @Test
    void shouldRejectPostOnSymbolsEndpoint()
            throws Exception {

        String path = BASE + "/symbols";

        assertProblem(
                mockMvc.perform(post(path)),
                405,
                "METHOD_NOT_ALLOWED",
                path);
    }

    @Test
    void shouldRejectDeleteOnTradesEndpoint()
            throws Exception {

        String path = BASE + "/trades/AAPL";

        assertProblem(
                mockMvc.perform(delete(path)),
                405,
                "METHOD_NOT_ALLOWED",
                path);
    }

    @Test
    void shouldRejectGetOnReplayEndpoint()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(get(path)),
                405,
                "METHOD_NOT_ALLOWED",
                path);
    }

    @Test
    void shouldReturnAllowedHttpMethods()
            throws Exception {

        String path = BASE + "/symbols";

        assertProblem(
                mockMvc.perform(post(path)),
                405,
                "METHOD_NOT_ALLOWED",
                path)
                .andExpect(header().string(
                        HttpHeaders.ALLOW,
                        containsString("GET")));
    }
    // =========================================
    // Unknown endpoint validation
    // =========================================

    @Test
    void shouldRejectUnknownApiEndpoint()
            throws Exception {

        String path = BASE + "/nonexistent-endpoint";

        assertProblem(
                mockMvc.perform(get(path)),
                404,
                "RESOURCE_NOT_FOUND",
                path);
    }

    @Test
    void shouldRejectUnknownNestedEndpoint()
            throws Exception {

        String path = BASE + "/symbols/nonexistent";

        assertProblem(
                mockMvc.perform(get(path)),
                404,
                "RESOURCE_NOT_FOUND",
                path);
    }
    // =========================================
    // Content type validation
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "text/plain",
            "application/xml",
            "application/octet-stream"
    })
    void shouldRejectUnsupportedReplayContentType(
            String contentType) throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.parseMediaType(
                                                contentType))
                                .content("""
                                        {"mode":"INSTANT"}
                                        """)),
                415,
                "UNSUPPORTED_MEDIA_TYPE",
                path);
    }
    // =========================================
    // Request body validation
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"mode\":",
            "{\"mode\":\"INSTANT\"",
            "[}",
            "not-json"
    })
    void shouldRejectMalformedJsonBody(
            String requestBody) throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(requestBody)),
                400,
                "MALFORMED_JSON",
                path);
    }

    @Test
    void shouldRejectEmptyRequestBody()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.APPLICATION_JSON)),
                400,
                "MALFORMED_JSON",
                path);
    }

    @Test
    void shouldRejectMissingRequiredReplayField()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content("{}")),
                400,
                "VALIDATION_FAILED",
                path);
    }
        // =========================================
    // Security assertion helper
    // =========================================

    private void assertNoSensitiveInformation(
            ResultActions result
    ) throws Exception {

        String response = result
                .andExpect(jsonPath("$.stackTrace")
                        .doesNotExist())
                .andExpect(jsonPath("$.exception")
                        .doesNotExist())
                .andExpect(jsonPath("$.trace")
                        .doesNotExist())
                .andExpect(jsonPath("$.cause")
                        .doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .toLowerCase(Locale.ROOT);

        String[] forbiddenPatterns = {
                "java.lang.",
                "java.sql.",
                "org.postgresql.",
                "org.springframework.",
                "com.marketpulse.sentinel.",
                "jdbc:postgresql:",
                "com.zaxxer.hikari.",
                "alpaca_api_key",
                "alpaca_api_secret",
                "db_password",
                "test_db_password",
                "marketpulse_app",
                "/users/anchalthool/"
        };

        for (String pattern : forbiddenPatterns) {

            assertFalse(
                    response.contains(pattern),
                    "Sensitive information exposed: " + pattern
            );
        }
    }
        // =========================================
    // Sensitive information leakage tests
    // =========================================

    @Test
    void shouldNotExposeInternalsForUnsupportedSymbol()
            throws Exception {

        String path = BASE + "/trades/UNKNOWN";

        assertNoSensitiveInformation(
                assertProblem(
                        mockMvc.perform(get(path)),
                        400,
                        "UNSUPPORTED_SYMBOL",
                        path
                )
        );
    }

    @Test
    void shouldNotExposeInternalsForInvalidLimit()
            throws Exception {

        String path = BASE + "/trades/AAPL";

        assertNoSensitiveInformation(
                assertProblem(
                        mockMvc.perform(
                                get(path)
                                        .param("limit", "abc")
                        ),
                        400,
                        "INVALID_REQUEST",
                        path
                )
        );
    }

    @Test
    void shouldNotExposeInternalsForMalformedUuid()
            throws Exception {

        String path = BASE + "/incidents/invalid-uuid";

        assertNoSensitiveInformation(
                assertProblem(
                        mockMvc.perform(get(path)),
                        400,
                        "INVALID_REQUEST",
                        path
                )
        );
    }

    @Test
    void shouldNotExposeInternalsForMalformedJson()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        assertNoSensitiveInformation(
                assertProblem(
                        mockMvc.perform(
                                post(path)
                                        .contentType(
                                                MediaType.APPLICATION_JSON
                                        )
                                        .content("{\"mode\":")
                        ),
                        400,
                        "MALFORMED_JSON",
                        path
                )
        );
    }

    @Test
    void shouldNotExposeInternalsForMissingIncident()
            throws Exception {

        String path = BASE + "/incidents/" +
                UUID.randomUUID();

        assertNoSensitiveInformation(
                assertProblem(
                        mockMvc.perform(get(path)),
                        404,
                        "INCIDENT_NOT_FOUND",
                        path
                )
        );
    }

    @Test
    void shouldNotExposeInternalsForUnknownEndpoint()
            throws Exception {

        String path = BASE + "/nonexistent-endpoint";

        assertNoSensitiveInformation(
                assertProblem(
                        mockMvc.perform(get(path)),
                        404,
                        "RESOURCE_NOT_FOUND",
                        path
                )
        );
    }
        @Test
    void shouldNotReflectInvalidQueryParameter()
            throws Exception {

        String marker =
                "SENSITIVE_TEST_MARKER_" + UUID.randomUUID();

        String path = BASE + "/trades/AAPL";

        String response = assertProblem(
                mockMvc.perform(
                        get(path).param("limit", marker)
                ),
                400,
                "INVALID_REQUEST",
                path
        )
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                response.contains(marker),
                "Rejected query parameter was exposed"
        );
    }

    @Test
    void shouldNotReflectInvalidReplayMode()
            throws Exception {

        String marker =
                "SENSITIVE_TEST_MARKER_" + UUID.randomUUID();

        String path = BASE + "/incidents/" +
                UUID.randomUUID() + "/replay";

        String requestBody = """
                {
                    "mode": "%s"
                }
                """.formatted(marker);

        String response = assertProblem(
                mockMvc.perform(
                        post(path)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                ),
                400,
                "INVALID_REPLAY_REQUEST",
                path
        )
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertFalse(
                response.contains(marker),
                "Rejected replay mode was exposed"
        );
    }
}