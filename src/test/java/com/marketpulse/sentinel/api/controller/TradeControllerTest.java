package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.api.dto.ListResponse;
import com.marketpulse.sentinel.api.dto.TradeResponse;
import com.marketpulse.sentinel.api.mapper.TradeMapper;
import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.service.TradeService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

class TradeControllerTest {

    private MockMvc mockMvc;

    private TradeService tradeService;

    @BeforeEach
    void setUp() {

        tradeService = mock(TradeService.class);

        TradeController controller =
                new TradeController(tradeService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private TradeResponse createTrade() {

        Instant time =
                Instant.parse("2026-12-15T15:30:00Z");

        MarketEvent event = new MarketEvent(
                "V",
                "AAPL",
                "trade-001",
                new BigDecimal("185.25"),
                new BigDecimal("100"),
                time,
                time.plusMillis(25)
        );

        return TradeMapper.toResponse(event);
    }

    @Test
    void shouldReturnHistoricalTrades() throws Exception {

        when(tradeService.getLatestTrades("AAPL", 5))
                .thenReturn(
                        ListResponse.of(
                                List.of(createTrade()),
                                5
                        )
                );

        mockMvc.perform(
                        get("/api/v1/trades/AAPL")
                                .param("limit", "5")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.data.count").value(1))
                .andExpect(jsonPath("$.data.limit").value(5))
                .andExpect(
                        jsonPath("$.data.items[0].symbol")
                                .value("AAPL")
                )
                .andExpect(
                        jsonPath("$.data.items[0].price")
                                .value(185.25)
                );
    }

    @Test
    void shouldUseDefaultLimit() throws Exception {

        when(tradeService.getLatestTrades("AAPL", 100))
                .thenReturn(ListResponse.of(List.of(), 100));

        mockMvc.perform(get("/api/v1/trades/AAPL"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.data.limit").value(100)
                );

        verify(tradeService)
                .getLatestTrades("AAPL", 100);
    }

    @Test
    void shouldReturnEmptyItems() throws Exception {

        when(tradeService.getLatestTrades("NVDA", 10))
                .thenReturn(ListResponse.of(List.of(), 10));

        mockMvc.perform(
                        get("/api/v1/trades/NVDA")
                                .param("limit", "10")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(0))
                .andExpect(jsonPath("$.data.items").isEmpty());
    }

    @Test
    void shouldRejectNonNumericLimit() throws Exception {

        mockMvc.perform(
                        get("/api/v1/trades/AAPL")
                                .param("limit", "abc")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tradeService);
    }

    @Test
    void shouldPassPathVariableToService()
            throws Exception {

        when(tradeService.getLatestTrades("aapl", 10))
                .thenReturn(ListResponse.of(List.of(), 10));

        mockMvc.perform(
                        get("/api/v1/trades/aapl")
                                .param("limit", "10")
                )
                .andExpect(status().isOk());

        verify(tradeService)
                .getLatestTrades("aapl", 10);
    }

    @Test
    void shouldRejectMissingSymbol() throws Exception {

        mockMvc.perform(get("/api/v1/trades"))
                .andExpect(status().isNotFound());

        verifyNoInteractions(tradeService);
    }
}