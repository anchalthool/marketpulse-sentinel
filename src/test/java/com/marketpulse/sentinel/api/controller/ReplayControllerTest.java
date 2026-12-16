package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.api.dto.AnomalyResponse;
import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.api.dto.ReplayResponse;
import com.marketpulse.sentinel.api.dto.ReplayedAnomalyResponse;

import com.marketpulse.sentinel.service.ReplayApplicationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class ReplayControllerTest {

    private MockMvc mockMvc;

    private ReplayApplicationService replayService;

    private UUID incidentId;

    private UUID replayId;

    private String endpoint;

    private static final Instant START =
            Instant.parse("2026-12-15T15:30:00Z");

    @BeforeEach
    void setUp() {

        replayService =
                mock(ReplayApplicationService.class);

        ReplayController controller =
                new ReplayController(replayService);

        LocalValidatorFactoryBean validator =
                new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();

        incidentId = UUID.randomUUID();

        replayId = UUID.randomUUID();

        endpoint = "/api/v1/incidents/"
                + incidentId
                + "/replay";
    }

    // -----------------------------------------
    // Successful replay requests
    // -----------------------------------------

    @Test
    void shouldAcceptInstantReplay()
            throws Exception {

        when(replayService.replay(
                eq(incidentId),
                any(ReplayRequestDto.class)
        )).thenReturn(createResponse("INSTANT"));

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "INSTANT"
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.data.replayId")
                        .value(replayId.toString()))
                .andExpect(jsonPath("$.data.incidentId")
                        .value(incidentId.toString()))
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.mode")
                        .value("INSTANT"))
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"));
    }

    @Test
    void shouldAcceptAcceleratedReplay()
            throws Exception {

        when(replayService.replay(
                eq(incidentId),
                any(ReplayRequestDto.class)
        )).thenReturn(createResponse("ACCELERATED"));

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "ACCELERATED",
                                    "speedMultiplier": 10
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode")
                        .value("ACCELERATED"));

        ArgumentCaptor<ReplayRequestDto> captor =
                ArgumentCaptor.forClass(
                        ReplayRequestDto.class
                );

        verify(replayService).replay(
                eq(incidentId),
                captor.capture()
        );

        ReplayRequestDto request = captor.getValue();

        assertEquals("ACCELERATED", request.mode());

        assertEquals(
                10.0,
                request.speedMultiplier(),
                0.001
        );
    }

    @Test
    void shouldAcceptRealTimeReplay()
            throws Exception {

        when(replayService.replay(
                eq(incidentId),
                any(ReplayRequestDto.class)
        )).thenReturn(createResponse("REAL_TIME"));

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "REAL_TIME"
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode")
                        .value("REAL_TIME"));
    }

    @Test
    void shouldReturnReplayStatistics()
            throws Exception {

        when(replayService.replay(
                eq(incidentId),
                any(ReplayRequestDto.class)
        )).thenReturn(createResponse("INSTANT"));

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "INSTANT"
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEvents")
                        .value(100))
                .andExpect(jsonPath("$.data.processedEvents")
                        .value(100))
                .andExpect(jsonPath("$.data.failedEvents")
                        .value(0))
                .andExpect(jsonPath("$.data.successRate")
                        .value(100.0))
                .andExpect(jsonPath("$.data.eventsPerSecond")
                        .value(1000.0))
                .andExpect(jsonPath(
                        "$.data.executionDurationMillis"
                ).value(100));
    }

    @Test
    void shouldReturnAnomalyComparison()
            throws Exception {

        when(replayService.replay(
                eq(incidentId),
                any(ReplayRequestDto.class)
        )).thenReturn(createResponse("INSTANT"));

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "INSTANT"
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.originalAnomalyReproduced"
                ).value(true))
                .andExpect(jsonPath("$.data.exactMatch")
                        .value(true))
                .andExpect(jsonPath("$.data.matchLevel")
                        .value("EXACT_MATCH"))
                .andExpect(jsonPath("$.data.differences")
                        .isEmpty())
                .andExpect(jsonPath(
                        "$.data.originalTrigger.type"
                ).value("HIGH_LATENCY"))
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies.length()"
                ).value(1))
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies[0].eventSequence"
                ).value(10))
                .andExpect(jsonPath(
                        "$.data.detectedAnomalies[0].anomaly.type"
                ).value("HIGH_LATENCY"));
    }

    // -----------------------------------------
    // Request binding and validation
    // -----------------------------------------

    @Test
    void shouldRejectMissingMode()
            throws Exception {

        assertBadRequest("""
                {}
                """);
    }

    @Test
    void shouldRejectNullMode()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": null
                }
                """);
    }

    @Test
    void shouldRejectBlankMode()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": "   "
                }
                """);
    }

    @Test
    void shouldRejectNegativeMultiplier()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": "ACCELERATED",
                    "speedMultiplier": -5
                }
                """);
    }

    @Test
    void shouldRejectZeroMultiplier()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": "ACCELERATED",
                    "speedMultiplier": 0
                }
                """);
    }

    @Test
    void shouldRejectExcessiveMultiplier()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": "ACCELERATED",
                    "speedMultiplier": 101
                }
                """);
    }

    @Test
    void shouldRejectNonNumericMultiplier()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": "ACCELERATED",
                    "speedMultiplier": "invalid"
                }
                """);
    }

    @Test
    void shouldRejectMalformedJson()
            throws Exception {

        assertBadRequest("""
                {
                    "mode": "INSTANT"
                """);
    }

    @Test
    void shouldRejectMissingRequestBody()
            throws Exception {

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(replayService);
    }

    @Test
    void shouldRejectInvalidIncidentUuid()
            throws Exception {

        mockMvc.perform(
                post("/api/v1/incidents/invalid-id/replay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "mode": "INSTANT"
                                }
                                """)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(replayService);
    }

    // -----------------------------------------
    // HTTP protocol validation
    // -----------------------------------------

    @Test
    void shouldRejectUnsupportedHttpMethod()
            throws Exception {

        mockMvc.perform(get(endpoint))
                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(replayService);
    }

    @Test
    void shouldRejectUnsupportedContentType()
            throws Exception {

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("INSTANT")
        )
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(replayService);
    }

    // -----------------------------------------
    // Helpers
    // -----------------------------------------

    private void assertBadRequest(String body)
            throws Exception {

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
        )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(replayService);
    }

    private ReplayResponse createResponse(String mode) {

        AnomalyResponse originalTrigger =
                new AnomalyResponse(
                        UUID.randomUUID(),
                        "HIGH_LATENCY",
                        "CRITICAL",
                        "AAPL",
                        START,
                        "High latency detected",
                        Map.of(
                                "tradeId", "trade-001",
                                "observedDelayMillis", "2500"
                        )
                );

        ReplayedAnomalyResponse replayedAnomaly =
                new ReplayedAnomalyResponse(
                        10L,
                        START,
                        originalTrigger
                );

        return new ReplayResponse(
                replayId,
                incidentId,
                "AAPL",
                mode,
                "COMPLETED",
                START,
                START.plusMillis(100),
                100L,
                100L,
                100L,
                0L,
                100.0,
                1000.0,
                true,
                true,
                "EXACT_MATCH",
                List.of(),
                originalTrigger,
                List.of(replayedAnomaly)
        );
    }
}