package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.persistence.TradeRepository;

import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;

import static org.mockito.Mockito.when;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class ErrorFailureApiIT extends BaseIntegrationTest {

    private static final String PATH =
            "/api/v1/trades/AAPL";

    private static final String SECRET_MARKER =
            "INTERNAL_SECRET_TEST_MARKER";

    @MockitoBean
    private TradeRepository tradeRepository;

    // =========================================
    // Reusable failure assertion
    // =========================================

    private ResultActions assertFailure(
            int expectedStatus,
            String expectedErrorCode
    ) throws Exception {

        return mockMvc.perform(
                        get(PATH).param("limit", "100")
                )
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
                        .value(PATH))

                .andExpect(jsonPath("$.errorCode")
                        .value(expectedErrorCode))

                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty())

                .andExpect(jsonPath("$.stackTrace")
                        .doesNotExist())

                .andExpect(jsonPath("$.exception")
                        .doesNotExist())

                .andExpect(content().string(
                        not(containsString(SECRET_MARKER))
                ));
    }

    // =========================================
    // Database connection failures
    // =========================================

    @Test
    void shouldHandleTransientConnectionFailure()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new SQLTransientConnectionException(
                        SECRET_MARKER,
                        "08001"
                )
        );

        assertFailure(
                503,
                "DATABASE_UNAVAILABLE"
        );
    }

    @Test
    void shouldHandleNonTransientConnectionFailure()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new SQLNonTransientConnectionException(
                        SECRET_MARKER,
                        "08006"
                )
        );

        assertFailure(
                503,
                "DATABASE_UNAVAILABLE"
        );
    }

    @Test
    void shouldHandleRecoverableDatabaseFailure()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new SQLRecoverableException(
                        SECRET_MARKER,
                        "08007"
                )
        );

        assertFailure(
                503,
                "DATABASE_UNAVAILABLE"
        );
    }

    @Test
    void shouldHandleConnectionFailureUsingSqlState()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new SQLException(
                        SECRET_MARKER,
                        "08003"
                )
        );

        assertFailure(
                503,
                "DATABASE_UNAVAILABLE"
        );
    }

    // =========================================
    // Database execution failures
    // =========================================

    @Test
    void shouldHandleSqlExecutionFailure()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new SQLException(
                        SECRET_MARKER,
                        "42601"
                )
        );

        assertFailure(
                500,
                "DATABASE_ERROR"
        );
    }

    @Test
    void shouldHandleSqlExceptionWithoutSqlState()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new SQLException(SECRET_MARKER)
        );

        assertFailure(
                500,
                "DATABASE_ERROR"
        );
    }

    // =========================================
    // Unexpected application failures
    // =========================================

    @Test
    void shouldHandleUnexpectedRuntimeException()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new RuntimeException(SECRET_MARKER)
        );

        assertFailure(
                500,
                "INTERNAL_ERROR"
        );
    }

    @Test
    void shouldHandleInternalIllegalArgumentException()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        )).thenThrow(
                new IllegalArgumentException(SECRET_MARKER)
        );

        assertFailure(
                500,
                "INTERNAL_ERROR"
        );
    }

    // =========================================
    // Recovery after failure
    // =========================================

    @Test
    void shouldServeSuccessfulRequestAfterFailure()
            throws Exception {

        when(tradeRepository.findLatestBySymbol(
                "AAPL", 100
        ))
                .thenThrow(
                        new SQLTransientConnectionException(
                                SECRET_MARKER,
                                "08006"
                        )
                )
                .thenReturn(java.util.List.of());

        assertFailure(
                503,
                "DATABASE_UNAVAILABLE"
        );

        mockMvc.perform(
                        get(PATH).param("limit", "100")
                )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success")
                        .value(true))

                .andExpect(jsonPath("$.data.items")
                        .isEmpty())

                .andExpect(jsonPath("$.data.count")
                        .value(0));
    }
}