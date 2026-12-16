package com.marketpulse.sentinel.api.exception;

import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.replay.IncidentNotFoundException;

import jakarta.validation.Valid;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import org.springframework.validation.beanvalidation
        .LocalValidatorFactoryBean;

import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;

import java.util.UUID;

import static org.hamcrest.Matchers.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    private LocalValidatorFactoryBean validator;

    private static final String BASE =
            "/test/errors";

    private static final String SENSITIVE_MESSAGE =
            "password=secret-test-password";

    @BeforeEach
    void setUp() {

        validator = new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new TestExceptionController()
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {

        validator.close();
    }

    // =========================================
    // Application-specific exceptions
    // =========================================

    @ParameterizedTest
    @CsvSource({
            "unsupported-symbol,400,UNSUPPORTED_SYMBOL",
            "invalid-request,400,INVALID_REQUEST",
            "invalid-replay,400,INVALID_REPLAY_REQUEST",
            "incident-not-found,404,INCIDENT_NOT_FOUND",
            "analytics-not-found,404,ANALYTICS_NOT_FOUND",
            "incident-incomplete,409,INCIDENT_NOT_COMPLETED",
            "replay-limit,422,REPLAY_LIMIT_EXCEEDED",
            "replay-capacity,429,REPLAY_CAPACITY_EXCEEDED"
    })
    void shouldMapApplicationExceptions(
            String scenario,
            int expectedStatus,
            String expectedCode
    ) throws Exception {

        assertProblem(
                scenario,
                expectedStatus,
                expectedCode
        );
    }

    // =========================================
    // Database exception classification
    // =========================================

    @ParameterizedTest
    @CsvSource({
            "08001,503,DATABASE_UNAVAILABLE",
            "08003,503,DATABASE_UNAVAILABLE",
            "08006,503,DATABASE_UNAVAILABLE",
            "23505,500,DATABASE_ERROR",
            "23503,500,DATABASE_ERROR",
            "40001,500,DATABASE_ERROR",
            "40P01,500,DATABASE_ERROR",
            "42601,500,DATABASE_ERROR",
            "42P01,500,DATABASE_ERROR"
    })
    void shouldClassifySqlState(
            String sqlState,
            int expectedStatus,
            String expectedCode
    ) throws Exception {

        mockMvc.perform(
                get(BASE + "/sql")
                        .param("state", sqlState)
        )
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))
                .andExpect(jsonPath("$.errorCode")
                        .value(expectedCode))
                .andExpect(content().string(
                        not(containsString(SENSITIVE_MESSAGE))
                ));
    }

    @Test
    void shouldHandleNullSqlState()
            throws Exception {

        assertProblem(
                "sql-null-state",
                500,
                "DATABASE_ERROR"
        );
    }

    @ParameterizedTest
    @CsvSource({
            "sql-transient-connection",
            "sql-nontransient-connection",
            "sql-recoverable"
    })
    void shouldRecognizeConnectionExceptionTypes(
            String scenario
    ) throws Exception {

        assertProblem(
                scenario,
                503,
                "DATABASE_UNAVAILABLE"
        );
    }

    // =========================================
    // Unexpected application errors
    // =========================================

    @Test
    void shouldHandleUnexpectedRuntimeException()
            throws Exception {

        assertProblem(
                "unexpected",
                500,
                "INTERNAL_ERROR"
        );
    }

    @Test
    void shouldNotClassifyInternalIllegalArgumentAs400()
            throws Exception {

        assertProblem(
                "internal-illegal-argument",
                500,
                "INTERNAL_ERROR"
        );
    }

    @Test
    void shouldNotClassifyInternalIllegalStateAs409()
            throws Exception {

        assertProblem(
                "internal-illegal-state",
                500,
                "INTERNAL_ERROR"
        );
    }

    // =========================================
    // Bean validation
    // =========================================

    @Test
    void shouldReturnValidationErrors()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "",
                                    "speedMultiplier": -5
                                }
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.errorCode")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.length()")
                        .value(2))
                .andExpect(jsonPath("$.errors[*].field")
                        .value(hasItems(
                                "mode",
                                "speedMultiplier"
                        )))
                .andExpect(jsonPath(
                        "$.errors[*].rejectedValue"
                ).doesNotExist());
    }

    @Test
    void shouldRejectMissingMode()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field")
                        .value("mode"));
    }

    @Test
    void shouldHandleMalformedJson()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mode":
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("MALFORMED_JSON"));
    }

    @Test
    void shouldHandleMissingRequestBody()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/validate")
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("MALFORMED_JSON"));
    }

    // =========================================
    // Spring MVC protocol exceptions
    // =========================================

    @Test
    void shouldHandleInvalidUuid()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/uuid/invalid-uuid")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldHandleInvalidNumericParameter()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/number")
                        .param("limit", "abc")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldHandleMissingRequiredParameter()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/number")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldHandleUnsupportedHttpMethod()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/validate")
        )
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errorCode")
                        .value("METHOD_NOT_ALLOWED"))
                .andExpect(header().string(
                        "Allow",
                        containsString("POST")
                ));
    }

    @Test
    void shouldHandleUnsupportedContentType()
            throws Exception {

        mockMvc.perform(
                post(BASE + "/validate")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("INSTANT")
        )
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_MEDIA_TYPE"));
    }

    // =========================================
    // Response contract and sanitization
    // =========================================

    @Test
    void shouldReturnCompleteProblemDetailContract()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/scenario/unsupported-symbol")
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.type").value(
                        "urn:marketpulse:error:unsupported-symbol"
                ))
                .andExpect(jsonPath("$.title")
                        .value("Unsupported Symbol"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.instance").value(
                        BASE + "/scenario/unsupported-symbol"
                ))
                .andExpect(jsonPath("$.errorCode").value(
                        "UNSUPPORTED_SYMBOL"
                ))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void shouldNotExposeSensitiveDatabaseDetails()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/sql")
                        .param("state", "42601")
        )
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(
                        not(containsString("secret-test-password"))
                ))
                .andExpect(content().string(
                        not(containsString("SQLException"))
                ))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }

    @Test
    void shouldNotExposeUnexpectedExceptionMessage()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/scenario/unexpected")
        )
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value(
                        "An unexpected error occurred."
                ))
                .andExpect(content().string(
                        not(containsString(SENSITIVE_MESSAGE))
                ));
    }

    @Test
    void shouldNotExposeQueryParametersInInstance()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/scenario/unexpected")
                        .param("token", "private-test-token")
        )
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.instance").value(
                        BASE + "/scenario/unexpected"
                ))
                .andExpect(content().string(
                        not(containsString("private-test-token"))
                ));
    }

    // =========================================
    // Assertion helper
    // =========================================

    private ResultActions assertProblem(
            String scenario,
            int expectedStatus,
            String expectedCode
    ) throws Exception {

        return mockMvc.perform(
                get(BASE + "/scenario/" + scenario)
        )
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))
                .andExpect(jsonPath("$.errorCode")
                        .value(expectedCode))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    // =========================================
    // Test-only controller
    // =========================================

    @RestController
    @RequestMapping(BASE)
    static class TestExceptionController {

        @GetMapping("/scenario/{scenario}")
        public void throwException(
                @PathVariable("scenario") String scenario
        ) throws SQLException {

            switch (scenario) {

                case "unsupported-symbol" ->
                        throw new UnsupportedSymbolException();

                case "invalid-request" ->
                        throw new InvalidRequestException(
                                "Invalid limit"
                        );

                case "invalid-replay" ->
                        throw new InvalidReplayRequestException(
                                "Invalid replay mode"
                        );

                case "incident-not-found" ->
                        throw new IncidentNotFoundException(
                                UUID.randomUUID()
                        );

                case "analytics-not-found" ->
                        throw new AnalyticsNotFoundException();

                case "incident-incomplete" ->
                        throw new IncidentNotCompletedException();

                case "replay-limit" ->
                        throw new ReplayLimitExceededException(
                                "Replay duration exceeded"
                        );

                case "replay-capacity" ->
                        throw new ReplayCapacityExceededException(
                                "No replay permits available"
                        );

                case "sql-null-state" ->
                        throw new SQLException(
                                SENSITIVE_MESSAGE
                        );

                case "sql-transient-connection" ->
                        throw new SQLTransientConnectionException(
                                SENSITIVE_MESSAGE
                        );

                case "sql-nontransient-connection" ->
                        throw new SQLNonTransientConnectionException(
                                SENSITIVE_MESSAGE
                        );

                case "sql-recoverable" ->
                        throw new SQLRecoverableException(
                                SENSITIVE_MESSAGE
                        );

                case "internal-illegal-argument" ->
                        throw new IllegalArgumentException(
                                SENSITIVE_MESSAGE
                        );

                case "internal-illegal-state" ->
                        throw new IllegalStateException(
                                SENSITIVE_MESSAGE
                        );

                default ->
                        throw new RuntimeException(
                                SENSITIVE_MESSAGE
                        );
            }
        }

        @GetMapping("/sql")
        public void throwSqlException(
                @RequestParam("state") String state
        ) throws SQLException {

            throw new SQLException(
                    SENSITIVE_MESSAGE,
                    state
            );
        }

        @PostMapping(
                value = "/validate",
                consumes = MediaType.APPLICATION_JSON_VALUE
        )
        public ReplayRequestDto validate(
                @Valid @RequestBody ReplayRequestDto request
        ) {

            return request;
        }

        @GetMapping("/uuid/{id}")
        public UUID validateUuid(
                @PathVariable("id") UUID id
        ) {

            return id;
        }

        @GetMapping("/number")
        public int validateNumber(
                @RequestParam("limit") int limit
        ) {

            return limit;
        }
    }
}