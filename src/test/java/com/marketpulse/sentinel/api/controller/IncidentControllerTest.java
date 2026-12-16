package com.marketpulse.sentinel.api.controller;

import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;
import com.marketpulse.sentinel.api.dto.*;
import com.marketpulse.sentinel.service.IncidentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

class IncidentControllerTest {

    private MockMvc mockMvc;

    private IncidentService service;

    private final UUID incidentId = UUID.fromString(
            "550e8400-e29b-41d4-a716-446655440000"
    );

    private final Instant time = Instant.parse(
            "2026-12-16T15:30:00Z"
    );

    @BeforeEach
    void setUp() {

        service = mock(IncidentService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new IncidentController(service)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private IncidentSummaryResponse createSummary() {

        return new IncidentSummaryResponse(
                incidentId,
                "AAPL",
                "PRICE_SPIKE",
                "CRITICAL",
                "COMPLETED",
                time.minusSeconds(60),
                time.plusSeconds(60),
                1
        );
    }

    private IncidentDetailResponse createDetail() {

        AnomalyResponse trigger = new AnomalyResponse(
                UUID.randomUUID(),
                "PRICE_SPIKE",
                "CRITICAL",
                "AAPL",
                time.plusMillis(25),
                "Test price anomaly",
                Map.of()
        );

        TradeResponse trade = new TradeResponse(
                "V",
                "AAPL",
                "trade-001",
                new BigDecimal("195.75"),
                new BigDecimal("100"),
                new BigDecimal("19575.00"),
                time,
                time.plusMillis(25),
                25L
        );

        RecordedEventResponse recordedEvent =
                new RecordedEventResponse(
                        1L,
                        time.plusMillis(25),
                        trade
                );

        return new IncidentDetailResponse(
                incidentId,
                "AAPL",
                "COMPLETED",
                trigger,
                time.minusSeconds(60),
                time.plusSeconds(60),
                1,
                List.of(recordedEvent)
        );
    }

    @Test
    void shouldReturnLatestIncidents() throws Exception {

        when(service.getLatestIncidents(20))
                .thenReturn(
                        ListResponse.of(
                                List.of(createSummary()), 20
                        )
                );

        mockMvc.perform(get("/api/v1/incidents"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.success").value(true))

                .andExpect(jsonPath("$.data.count").value(1))

                .andExpect(jsonPath("$.data.limit").value(20))

                .andExpect(
                        jsonPath("$.data.items[0].symbol")
                                .value("AAPL")
                );
    }

    @Test
    void shouldUseDefaultLimit() throws Exception {

        when(service.getLatestIncidents(20))
                .thenReturn(
                        ListResponse.of(List.of(), 20)
                );

        mockMvc.perform(get("/api/v1/incidents"))
                .andExpect(status().isOk());

        verify(service).getLatestIncidents(20);
    }

    @Test
    void shouldAcceptCustomLimit() throws Exception {

        when(service.getLatestIncidents(5))
                .thenReturn(
                        ListResponse.of(List.of(), 5)
                );

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("limit", "5")
        )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.limit").value(5));

        verify(service).getLatestIncidents(5);
    }

    @Test
    void shouldReturnEmptyList() throws Exception {

        when(service.getLatestIncidents(20))
                .thenReturn(
                        ListResponse.of(List.of(), 20)
                );

        mockMvc.perform(get("/api/v1/incidents"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.items").isEmpty())

                .andExpect(jsonPath("$.data.count").value(0));
    }

    @Test
    void shouldNotIncludeEventsInSummary()
            throws Exception {

        when(service.getLatestIncidents(20))
                .thenReturn(
                        ListResponse.of(
                                List.of(createSummary()), 20
                        )
                );

        mockMvc.perform(get("/api/v1/incidents"))

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.items[0].events")
                                .doesNotExist()
                );
    }

    @Test
    void shouldReturnIncidentDetails() throws Exception {

        when(service.getIncident(incidentId))
                .thenReturn(Optional.of(createDetail()));

        mockMvc.perform(
                get("/api/v1/incidents/{incidentId}", incidentId)
        )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.incidentId")
                                .value(incidentId.toString())
                )

                .andExpect(
                        jsonPath("$.data.symbol").value("AAPL")
                )

                .andExpect(
                        jsonPath("$.data.trigger.type")
                                .value("PRICE_SPIKE")
                )

                .andExpect(
                        jsonPath("$.data.eventCount").value(1)
                );
    }

    @Test
    void shouldReturnRecordedEvents() throws Exception {

        when(service.getIncident(incidentId))
                .thenReturn(Optional.of(createDetail()));

        mockMvc.perform(
                get("/api/v1/incidents/{incidentId}", incidentId)
        )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.events.length()")
                                .value(1)
                )

                .andExpect(
                        jsonPath("$.data.events[0].sequence")
                                .value(1)
                )

                .andExpect(
                        jsonPath("$.data.events[0].event.price")
                                .value(195.75)
                )

                .andExpect(
                        jsonPath(
                            "$.data.events[0].event.observedDelayMillis"
                        ).value(25)
                );
    }

    @Test
    void shouldReturn404ForMissingIncident()
            throws Exception {

        when(service.getIncident(incidentId))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                get("/api/v1/incidents/{incidentId}", incidentId)
        )

                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectInvalidUuid() throws Exception {

        mockMvc.perform(
                get("/api/v1/incidents/invalid-id")
        )

                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void shouldFilterBySymbol() throws Exception {

        when(service.getIncidentsBySymbol("AAPL", 20))
                .thenReturn(
                        ListResponse.of(
                                List.of(createSummary()), 20
                        )
                );

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("symbol", "AAPL")
        )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.items[0].symbol")
                                .value("AAPL")
                );

        verify(service).getIncidentsBySymbol("AAPL", 20);
    }

    @Test
    void shouldPassLowercaseSymbolToService()
            throws Exception {

        when(service.getIncidentsBySymbol("aapl", 20))
                .thenReturn(
                        ListResponse.of(List.of(), 20)
                );

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("symbol", "aapl")
        )

                .andExpect(status().isOk());

        verify(service).getIncidentsBySymbol("aapl", 20);
    }

    @Test
    void shouldFilterByAnomalyType() throws Exception {

        when(service.getIncidentsByAnomalyType(
                "PRICE_SPIKE", 20
        )).thenReturn(
                ListResponse.of(
                        List.of(createSummary()), 20
                )
        );

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("anomalyType", "PRICE_SPIKE")
        )

                .andExpect(status().isOk())

                .andExpect(
                        jsonPath("$.data.items[0].triggerType")
                                .value("PRICE_SPIKE")
                );
    }

    @Test
    void shouldSupportFilterWithLimit() throws Exception {

        when(service.getIncidentsBySymbol("NVDA", 5))
                .thenReturn(
                        ListResponse.of(List.of(), 5)
                );

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("symbol", "NVDA")
                        .param("limit", "5")
        )

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.data.limit").value(5));

        verify(service).getIncidentsBySymbol("NVDA", 5);
    }

    @Test
    void shouldRejectCombinedFilters() throws Exception {

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("symbol", "AAPL")
                        .param("anomalyType", "PRICE_SPIKE")
        )

                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void shouldRejectNonnumericLimit() throws Exception {

        mockMvc.perform(
                get("/api/v1/incidents")
                        .param("limit", "abc")
        )

                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void shouldIncludeResponseTimestamp()
            throws Exception {

        when(service.getLatestIncidents(20))
                .thenReturn(
                        ListResponse.of(List.of(), 20)
                );

        mockMvc.perform(get("/api/v1/incidents"))

                .andExpect(status().isOk())

                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldRejectPostRequest() throws Exception {

        mockMvc.perform(post("/api/v1/incidents"))

                .andExpect(status().isMethodNotAllowed());

        verifyNoInteractions(service);
    }
}