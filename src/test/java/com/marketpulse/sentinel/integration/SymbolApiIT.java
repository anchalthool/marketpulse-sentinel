package com.marketpulse.sentinel.integration;

import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class SymbolApiIT extends BaseIntegrationTest {

    private static final String BASE = "/api/v1";

    @Test
    void shouldReturnAllConfiguredSymbols()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/symbols")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(5))
                .andExpect(jsonPath("$.data[*].symbol")
                        .value(containsInAnyOrder(
                                "AAPL",
                                "NVDA",
                                "MSFT",
                                "GS",
                                "JPM"
                        )));
    }

    @Test
    void shouldReturnSymbolsInSortedOrder()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/symbols")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].symbol")
                        .value(contains(
                                "AAPL",
                                "GS",
                                "JPM",
                                "MSFT",
                                "NVDA"
                        )));
    }

    @Test
    void shouldReturnStandardSuccessResponse()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/symbols")
        )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void shouldRejectUnsupportedTradeSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/trades/UNKNOWN")
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));
    }

    @Test
    void shouldRejectUnsupportedAnalyticsSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/analytics/UNKNOWN")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));
    }

    @Test
    void shouldRejectUnsupportedHealthSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/health/UNKNOWN")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));
    }

    @Test
    void shouldNormalizeLowercaseSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/health/aapl")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"));
    }

    @Test
    void shouldNormalizeWhitespaceAroundSymbol()
            throws Exception {

        mockMvc.perform(
                get(BASE + "/health/{symbol}", " AAPL ")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"));
    }
}