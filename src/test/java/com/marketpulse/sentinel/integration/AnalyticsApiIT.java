package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.analytics.AnalyticsRegistry;
import com.marketpulse.sentinel.analytics.AnalyticsSnapshot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.Instant;

import static org.hamcrest.Matchers.*;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class AnalyticsApiIT extends BaseIntegrationTest {

    private static final String BASE =
            "/api/v1/analytics";

    private static final Instant EVENT_TIME =
            Instant.parse("2026-12-15T15:00:00Z");

    private static final Instant UPDATED_TIME =
            EVENT_TIME.plusMillis(25);

    @Autowired
    private AnalyticsRegistry analyticsRegistry;

    @BeforeEach
    void prepareRegistry() {

        analyticsRegistry.clear();
    }

    @AfterEach
    void cleanRegistry() {

        analyticsRegistry.clear();
    }

    // =========================================
    // Empty analytics registry
    // =========================================

    @Test
    void shouldReturnEmptyAnalytics()
            throws Exception {

        mockMvc.perform(
                get(BASE)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()")
                        .value(0));
    }

    @Test
    void shouldReturn404WhenAnalyticsAreUnavailable()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.errorCode")
                        .value("ANALYTICS_NOT_FOUND"));
    }

    // =========================================
    // Analytics retrieval
    // =========================================

    @Test
    void shouldReturnSingleAnalyticsSnapshot()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.lastPrice")
                        .value(195.50))
                .andExpect(jsonPath("$.data.tradeCount")
                        .value(100));
    }

    @Test
    void shouldReturnAllAnalyticsSnapshots()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());
        analyticsRegistry.publish(createNvidiaSnapshot());

        mockMvc.perform(
                get(BASE)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()")
                        .value(2))
                .andExpect(jsonPath("$.data[*].symbol")
                        .value(containsInAnyOrder(
                                "AAPL",
                                "NVDA"
                        )));
    }

    @Test
    void shouldReturnAnalyticsInSortedOrder()
            throws Exception {

        analyticsRegistry.publish(createNvidiaSnapshot());
        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].symbol")
                        .value(contains(
                                "AAPL",
                                "NVDA"
                        )));
    }

    @Test
    void shouldRetrieveOnlyRequestedSymbol()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());
        analyticsRegistry.publish(createNvidiaSnapshot());

        mockMvc.perform(
                get(BASE + "/NVDA")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.symbol")
                        .value("NVDA"))
                .andExpect(jsonPath("$.data.lastPrice")
                        .value(145.25))
                .andExpect(jsonPath("$.data.tradeCount")
                        .value(50));
    }

    // =========================================
    // Financial indicators
    // =========================================

    @Test
    void shouldPreserveMovingAverages()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sma20")
                        .value(194.20))
                .andExpect(jsonPath("$.data.sma50")
                        .value(193.80));
    }

    @Test
    void shouldRepresentUnavailableSma200AsNull()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sma200")
                        .hasJsonPath())
                .andExpect(jsonPath("$.data.sma200")
                        .value(nullValue()));
    }

    @Test
    void shouldPreserveVwapAndTotalVolume()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vwap")
                        .value(194.75))
                .andExpect(jsonPath("$.data.totalVolume")
                        .value(5000.0));
    }

    @Test
    void shouldPreserveRollingVolatility()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.volatility")
                        .value(closeTo(
                                0.0025,
                                0.000000001
                        )));
    }

    @Test
    void shouldPreserveRollingPriceRange()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rollingHigh")
                        .value(196.0))
                .andExpect(jsonPath("$.data.rollingLow")
                        .value(192.0))
                .andExpect(jsonPath("$.data.rollingRange")
                        .value(4.0));
    }

    @Test
    void shouldPreserveAnalyticsTimestamps()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lastEventTime")
                        .value(EVENT_TIME.toString()))
                .andExpect(jsonPath("$.data.updatedAt")
                        .value(UPDATED_TIME.toString()))
                .andExpect(jsonPath("$.timestamp")
                        .isNotEmpty());
    }

    // =========================================
    // Shared registry state
    // =========================================

    @Test
    void shouldReturnUpdatedAnalyticsSnapshot()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lastPrice")
                        .value(195.50))
                .andExpect(jsonPath("$.data.tradeCount")
                        .value(100));

        analyticsRegistry.publish(
                createUpdatedAppleSnapshot()
        );

        mockMvc.perform(
                get(BASE + "/AAPL")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.lastPrice")
                        .value(197.00))
                .andExpect(jsonPath("$.data.tradeCount")
                        .value(101));

        assertEquals(1, analyticsRegistry.size());
    }

    @Test
    void shouldReflectRegistryClearOperation()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()")
                        .value(1));

        analyticsRegistry.clear();

        mockMvc.perform(
                get(BASE)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()")
                        .value(0));
    }

    // =========================================
    // Symbol validation
    // =========================================

    @Test
    void shouldNormalizeLowercaseSymbol()
            throws Exception {

        analyticsRegistry.publish(createAppleSnapshot());

        mockMvc.perform(
                get(BASE + "/aapl")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"));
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
    // Test fixtures
    // =========================================

    private AnalyticsSnapshot createAppleSnapshot() {

        return new AnalyticsSnapshot(
                "AAPL",
                decimal("195.50"),
                100L,
                decimal("194.20"),
                decimal("193.80"),
                null,
                decimal("194.75"),
                decimal("5000"),
                0.0025,
                decimal("196.00"),
                decimal("192.00"),
                decimal("4.00"),
                EVENT_TIME,
                UPDATED_TIME
        );
    }

    private AnalyticsSnapshot createNvidiaSnapshot() {

        return new AnalyticsSnapshot(
                "NVDA",
                decimal("145.25"),
                50L,
                decimal("144.10"),
                decimal("143.50"),
                null,
                decimal("144.50"),
                decimal("2500"),
                0.0035,
                decimal("146.00"),
                decimal("142.00"),
                decimal("4.00"),
                EVENT_TIME,
                UPDATED_TIME
        );
    }

    private AnalyticsSnapshot createUpdatedAppleSnapshot() {

        return new AnalyticsSnapshot(
                "AAPL",
                decimal("197.00"),
                101L,
                decimal("194.35"),
                decimal("193.90"),
                null,
                decimal("194.80"),
                decimal("5010"),
                0.0027,
                decimal("197.00"),
                decimal("192.00"),
                decimal("5.00"),
                EVENT_TIME.plusSeconds(1),
                UPDATED_TIME.plusSeconds(1)
        );
    }

    private BigDecimal decimal(String value) {

        return new BigDecimal(value);
    }
}