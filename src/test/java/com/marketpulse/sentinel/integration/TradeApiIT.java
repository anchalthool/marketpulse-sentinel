package com.marketpulse.sentinel.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.MediaType;

import java.math.BigDecimal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class TradeApiIT extends BaseIntegrationTest {

    private static final String BASE =
            "/api/v1/trades";

    private static final Instant START =
            Instant.parse("2099-01-05T15:00:00Z");

    private String testPrefix;

    @BeforeEach
    void insertTestTrades() throws SQLException {

        testPrefix = "IT-" + UUID.randomUUID() + "-";

        try (
                Connection connection =
                        databaseConnection.getConnection()
        ) {

            DatabaseSafetyGuard.requireTestDatabase(
                    connection
            );

            connection.setAutoCommit(false);

            try {

                insertTrade(
                        connection,
                        "AAPL",
                        "1",
                        "190.00",
                        "10",
                        START
                );

                insertTrade(
                        connection,
                        "AAPL",
                        "2",
                        "191.00",
                        "20",
                        START.plusSeconds(1)
                );

                insertTrade(
                        connection,
                        "AAPL",
                        "3",
                        "192.00",
                        "30",
                        START.plusSeconds(2)
                );

                insertTrade(
                        connection,
                        "NVDA",
                        "4",
                        "140.00",
                        "40",
                        START.plusSeconds(3)
                );

                insertTrade(
                        connection,
                        "NVDA",
                        "5",
                        "141.00",
                        "50",
                        START.plusSeconds(4)
                );

                connection.commit();

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

    @AfterEach
    void deleteTestTrades() throws SQLException {

        if (testPrefix == null) {
            return;
        }

        String sql = """
                DELETE FROM market_trades
                WHERE trade_id LIKE ?
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection()
        ) {

            DatabaseSafetyGuard.requireTestDatabase(
                    connection
            );

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(sql)
            ) {

                statement.setString(
                        1,
                        testPrefix + "%"
                );

                statement.executeUpdate();
            }
        }
    }

    // =========================================
    // Successful trade retrieval
    // =========================================

    @Test
    void shouldRetrieveLatestAppleTrades()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "3")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.count").value(3))
                .andExpect(jsonPath("$.data.limit").value(3))
                .andExpect(jsonPath("$.data.items.length()")
                        .value(3))
                .andExpect(jsonPath("$.data.items[*].tradeId")
                        .value(contains(
                                testPrefix + "3",
                                testPrefix + "2",
                                testPrefix + "1"
                        )));
    }

    @Test
    void shouldReturnTradesInDescendingTimeOrder()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "3")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.items[0].eventTime"
                ).value(START.plusSeconds(2).toString()))
                .andExpect(jsonPath(
                        "$.data.items[1].eventTime"
                ).value(START.plusSeconds(1).toString()))
                .andExpect(jsonPath(
                        "$.data.items[2].eventTime"
                ).value(START.toString()));
    }

    @Test
    void shouldFilterTradesBySymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/NVDA")
                        .param("limit", "2")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2))
                .andExpect(jsonPath("$.data.items[*].symbol")
                        .value(everyItem(is("NVDA"))))
                .andExpect(jsonPath("$.data.items[*].tradeId")
                        .value(contains(
                                testPrefix + "5",
                                testPrefix + "4"
                        )));
    }

    @Test
    void shouldApplyRequestedLimit()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "2")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2))
                .andExpect(jsonPath("$.data.limit").value(2))
                .andExpect(jsonPath("$.data.items.length()")
                        .value(2))
                .andExpect(jsonPath("$.data.items[0].tradeId")
                        .value(testPrefix + "3"))
                .andExpect(jsonPath("$.data.items[1].tradeId")
                        .value(testPrefix + "2"));
    }

    @Test
    void shouldReturnSingleLatestTrade()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(1))
                .andExpect(jsonPath("$.data.items[0].tradeId")
                        .value(testPrefix + "3"));
    }

    @Test
    void shouldUseDefaultLimit()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.limit").value(100))
                .andExpect(jsonPath("$.data.count")
                        .value(lessThanOrEqualTo(100)))
                .andExpect(jsonPath("$.data.items[0].tradeId")
                        .value(testPrefix + "3"));
    }

    @Test
    void shouldAcceptMaximumLimit()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "1000")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.limit").value(1000))
                .andExpect(jsonPath("$.data.count")
                        .value(lessThanOrEqualTo(1000)));
    }

    // =========================================
    // Financial values
    // =========================================

    @Test
    void shouldPreservePriceAndQuantity()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].price")
                        .value(192.0))
                .andExpect(jsonPath("$.data.items[0].quantity")
                        .value(30.0));
    }

    @Test
    void shouldCalculateNotionalValue()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.items[0].notionalValue"
                ).value(5760.0));
    }

    @Test
    void shouldCalculateObservedDelay()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.items[0].observedDelayMillis"
                ).value(25));
    }

    @Test
    void shouldPreserveExchangeAndTradeIdentity()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].exchange")
                        .value("V"))
                .andExpect(jsonPath("$.data.items[0].tradeId")
                        .value(testPrefix + "3"))
                .andExpect(jsonPath("$.data.items[0].symbol")
                        .value("AAPL"));
    }

    // =========================================
    // Input normalization
    // =========================================

    @Test
    void shouldNormalizeLowercaseSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/aapl")
                        .param("limit", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.items[0].tradeId")
                        .value(testPrefix + "3"));
    }

    // =========================================
    // Invalid requests
    // =========================================

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1001})
    void shouldRejectInvalidLimit(int limit)
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", String.valueOf(limit))
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldRejectNonNumericLimit()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
                        .param("limit", "abc")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldRejectUnsupportedSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/UNKNOWN")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));
    }

    // =========================================
    // Test fixture helper
    // =========================================

    private void insertTrade(
            Connection connection,
            String symbol,
            String tradeSuffix,
            String price,
            String quantity,
            Instant eventTime
    ) throws SQLException {

        String sql = """
                INSERT INTO market_trades (
                    trade_id,
                    symbol,
                    exchange,
                    price,
                    quantity,
                    event_time,
                    received_time
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(
                    1,
                    testPrefix + tradeSuffix
            );

            statement.setString(2, symbol);

            statement.setString(3, "V");

            statement.setBigDecimal(
                    4,
                    new BigDecimal(price)
            );

            statement.setBigDecimal(
                    5,
                    new BigDecimal(quantity)
            );

            statement.setTimestamp(
                    6,
                    Timestamp.from(eventTime)
            );

            statement.setTimestamp(
                    7,
                    Timestamp.from(
                            eventTime.plusMillis(25)
                    )
            );

            statement.executeUpdate();
        }
    }
}