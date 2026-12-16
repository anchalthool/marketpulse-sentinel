package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.api.dto.AnomalySummaryResponse;
import com.marketpulse.sentinel.service.AnomalyService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AnomalyControllerTest {

    private MockMvc mockMvc;
    private AnomalyService service;

    @BeforeEach
    void setUp() {

        service = mock(AnomalyService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AnomalyController(service)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Map<String, Long> createEmptyCounts() {

        Map<String, Long> counts = new LinkedHashMap<>();

        for (AnomalyType type : AnomalyType.values()) {
            counts.put(type.name(), 0L);
        }

        return counts;
    }

    private AnomalySummaryResponse createResponse() {

        Map<String, Long> counts = createEmptyCounts();

        counts.put("HIGH_LATENCY", 8L);
        counts.put("PRICE_SPIKE", 2L);

        return new AnomalySummaryResponse(
                10,
                2,
                counts
        );
    }

    @Test
    void shouldReturnAnomalySummary() throws Exception {

        when(service.getSummary()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/anomalies/summary"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success").value(true))

                .andExpect(jsonPath("$.data.totalAnomalies").value(10))

                .andExpect(jsonPath("$.data.criticalAnomalies").value(2));
    }

    @Test
    void shouldReturnCountsByType() throws Exception {

        when(service.getSummary()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/anomalies/summary"))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.countsByType.HIGH_LATENCY")
                                .value(8)
                )

                .andExpect(
                        jsonPath("$.data.countsByType.PRICE_SPIKE")
                                .value(2)
                )

                .andExpect(
                        jsonPath("$.data.countsByType.STALE_FEED")
                                .value(0)
                );
    }

    @Test
    void shouldReturnZeroCountsWhenNoAnomaliesExist()
            throws Exception {

        when(service.getSummary()).thenReturn(

                new AnomalySummaryResponse(
                        0,
                        0,
                        createEmptyCounts()
                )
        );

        mockMvc.perform(get("/api/v1/anomalies/summary"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.totalAnomalies").value(0))

                .andExpect(jsonPath("$.data.criticalAnomalies").value(0));
    }

    @Test
    void shouldIncludeEveryAnomalyType() throws Exception {

        when(service.getSummary()).thenReturn(
                createResponse()
        );

        var result = mockMvc.perform(
                get("/api/v1/anomalies/summary")
        ).andExpect(status().isOk());

        for (AnomalyType type : AnomalyType.values()) {

            result.andExpect(
                    jsonPath(
                            "$.data.countsByType." + type.name()
                    ).exists()
            );
        }
    }

    @Test
    void shouldIncludeTimestamp() throws Exception {

        when(service.getSummary()).thenReturn(
                createResponse()
        );

        mockMvc.perform(get("/api/v1/anomalies/summary"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldRejectPostRequest() throws Exception {

        mockMvc.perform(post("/api/v1/anomalies/summary"))

                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(service);
    }
}