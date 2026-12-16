package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.api.dto.FeedHealthResponse;
import com.marketpulse.sentinel.service.HealthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HealthControllerTest {

    private MockMvc mockMvc;
    private HealthService service;

    @BeforeEach
    void setUp() {

        service = mock(HealthService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new HealthController(service)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnAllHealthStates() throws Exception {

        when(service.getAllHealth()).thenReturn(
                List.of(
                        new FeedHealthResponse("AAPL", "HEALTHY"),
                        new FeedHealthResponse("NVDA", "DEGRADED")
                )
        );

        mockMvc.perform(get("/api/v1/health"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success").value(true))

                .andExpect(jsonPath("$.data.length()").value(2))

                .andExpect(jsonPath("$.data[0].symbol").value("AAPL"))

                .andExpect(jsonPath("$.data[0].health").value("HEALTHY"))

                .andExpect(jsonPath("$.data[1].symbol").value("NVDA"));
    }

    @Test
    void shouldReturnIndividualHealth() throws Exception {

        when(service.getHealth("AAPL")).thenReturn(
                new FeedHealthResponse("AAPL", "HEALTHY")
        );

        mockMvc.perform(get("/api/v1/health/AAPL"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.symbol").value("AAPL"))

                .andExpect(jsonPath("$.data.health").value("HEALTHY"));
    }

    @Test
    void shouldPassLowercaseSymbolToService() throws Exception {

        when(service.getHealth("aapl")).thenReturn(
                new FeedHealthResponse("AAPL", "HEALTHY")
        );

        mockMvc.perform(get("/api/v1/health/aapl"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.symbol").value("AAPL"));

        verify(service).getHealth("aapl");
    }

    @Test
    void shouldReturn200ForUnhealthyFeed() throws Exception {

        when(service.getHealth("NVDA")).thenReturn(
                new FeedHealthResponse("NVDA", "UNHEALTHY")
        );

        mockMvc.perform(get("/api/v1/health/NVDA"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success").value(true))

                .andExpect(jsonPath("$.data.health").value("UNHEALTHY"));
    }

    @Test
    void shouldIncludeResponseTimestamp() throws Exception {

        when(service.getAllHealth()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/health"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldRejectPostRequest() throws Exception {

        mockMvc.perform(post("/api/v1/health"))

                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(service);
    }
}