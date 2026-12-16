package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.api.dto.MarketMetricsResponse;
import com.marketpulse.sentinel.api.dto.PersistenceMetricsResponse;
import com.marketpulse.sentinel.api.dto.MetricsResponse;

import com.marketpulse.sentinel.service.MetricsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MetricsControllerTest {

    private MockMvc mockMvc;
    private MetricsService service;

    @BeforeEach
    void setUp() {

        service = mock(MetricsService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new MetricsController(service)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private MetricsResponse createResponse() {

        return new MetricsResponse(

                new MarketMetricsResponse(
                        1000,
                        950,
                        940,
                        50,
                        2,
                        5.0
                ),

                new PersistenceMetricsResponse(
                        900,
                        20,
                        0,
                        5,
                        3,
                        10
                )
        );
    }

    @Test
    void shouldReturnMarketMetrics() throws Exception {

        when(service.getMetrics()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/metrics"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success").value(true))

                .andExpect(jsonPath("$.data.market.received").value(1000))

                .andExpect(jsonPath("$.data.market.published").value(950))

                .andExpect(jsonPath("$.data.market.processed").value(940))

                .andExpect(jsonPath("$.data.market.rejected").value(50))

                .andExpect(jsonPath("$.data.market.failed").value(2));
    }

    @Test
    void shouldReturnPersistenceMetrics() throws Exception {

        when(service.getMetrics()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/metrics"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.persistence.inserted").value(900))

                .andExpect(jsonPath("$.data.persistence.duplicates").value(20))

                .andExpect(jsonPath("$.data.persistence.unknown").value(0))

                .andExpect(jsonPath("$.data.persistence.rejected").value(5))

                .andExpect(jsonPath("$.data.persistence.failed").value(3))

                .andExpect(jsonPath("$.data.persistence.batches").value(10));
    }

    @Test
    void shouldReturnRejectionRate() throws Exception {

        when(service.getMetrics()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/metrics"))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.market.rejectionRate")
                                .value(5.0)
                );
    }

    @Test
    void shouldIncludeTimestamp() throws Exception {

        when(service.getMetrics()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/metrics"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldInvokeServiceOnce() throws Exception {

        when(service.getMetrics()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/metrics"))

                .andExpect(status().isOk());

        verify(service, times(1)).getMetrics();
    }

    @Test
    void shouldRejectPostRequest() throws Exception {

        mockMvc.perform(post("/api/v1/metrics"))

                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(service);
    }
}