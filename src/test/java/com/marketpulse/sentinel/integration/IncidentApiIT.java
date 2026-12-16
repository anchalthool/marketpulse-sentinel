package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.incident.MarketIncident;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IncidentApiIT extends BaseIncidentIntegrationTest {

    private static final String BASE = "/api/v1/incidents";

    private static final Instant START = Instant.parse("2099-01-05T15:00:00Z");

    private MarketIncident incidentA;
    private MarketIncident incidentB;
    private MarketIncident incidentC;

    // =========================================
    // Prepare database fixtures
    // =========================================

    @BeforeEach
    void prepareIncidents() throws Exception {

        incidentA = persistIncident(
                IncidentTestFixtures.completedIncident(
                        "AAPL",
                        AnomalyType.HIGH_LATENCY,
                        START));

        incidentB = persistIncident(
                IncidentTestFixtures.completedIncident(
                        "NVDA",
                        AnomalyType.PRICE_SPIKE,
                        START.plusSeconds(600)));

        incidentC = persistIncident(
                IncidentTestFixtures.completedIncident(
                        "AAPL",
                        AnomalyType.PRICE_SPIKE,
                        START.plusSeconds(1200)));
    }

    // =========================================
    // Incident listing
    // =========================================

    @Test
    void shouldListPersistedIncidents()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.items[*].incidentId")
                        .value(hasItem(
                                incidentA.incidentId().toString())))
                .andExpect(jsonPath("$.data.items[*].incidentId")
                        .value(hasItem(
                                incidentB.incidentId().toString())))
                .andExpect(jsonPath("$.data.items[*].incidentId")
                        .value(hasItem(
                                incidentC.incidentId().toString())));
    }

    @Test
    void shouldReturnLatestIncidentsFirst()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].incidentId")
                        .value(incidentC.incidentId().toString()))
                .andExpect(jsonPath("$.data.items[1].incidentId")
                        .value(incidentB.incidentId().toString()))
                .andExpect(jsonPath("$.data.items[2].incidentId")
                        .value(incidentA.incidentId().toString()));
    }

    // =========================================
    // Symbol filtering
    // =========================================

    @Test
    void shouldFilterIncidentsBySymbol()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("symbol", "AAPL")
                .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count")
                        .value(2))
                .andExpect(jsonPath("$.data.items[*].symbol")
                        .value(everyItem(is("AAPL"))))
                .andExpect(jsonPath("$.data.items[0].incidentId")
                        .value(incidentC.incidentId().toString()))
                .andExpect(jsonPath("$.data.items[1].incidentId")
                        .value(incidentA.incidentId().toString()));
    }

    @Test
    void shouldNormalizeLowercaseSymbol()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("symbol", "aapl")
                .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count")
                        .value(2))
                .andExpect(jsonPath("$.data.items[*].symbol")
                        .value(everyItem(is("AAPL"))));
    }

    // =========================================
    // Anomaly type filtering
    // =========================================

    @Test
    void shouldFilterIncidentsByAnomalyType()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("anomalyType", "PRICE_SPIKE")
                .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count")
                        .value(2))
                .andExpect(jsonPath("$.data.items[*].triggerType")
                        .value(everyItem(is("PRICE_SPIKE"))))
                .andExpect(jsonPath("$.data.items[0].incidentId")
                        .value(incidentC.incidentId().toString()))
                .andExpect(jsonPath("$.data.items[1].incidentId")
                        .value(incidentB.incidentId().toString()));
    }

    @Test
    void shouldNormalizeLowercaseAnomalyType()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("anomalyType", "price_spike")
                .param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count")
                        .value(2))
                .andExpect(jsonPath("$.data.items[*].triggerType")
                        .value(everyItem(is("PRICE_SPIKE"))));
    }

    // =========================================
    // Result limits
    // =========================================

    @Test
    void shouldRespectRequestedLimit()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.limit")
                        .value(1))
                .andExpect(jsonPath("$.data.count")
                        .value(1))
                .andExpect(jsonPath("$.data.items.length()")
                        .value(1))
                .andExpect(jsonPath("$.data.items[0].incidentId")
                        .value(incidentC.incidentId().toString()));
    }

    @Test
    void shouldUseDefaultLimit()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.limit")
                        .value(20))
                .andExpect(jsonPath("$.data.count")
                        .value(lessThanOrEqualTo(20)));
    }

    @Test
    void shouldAcceptMaximumLimit()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("limit", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.limit")
                        .value(100))
                .andExpect(jsonPath("$.data.count")
                        .value(lessThanOrEqualTo(100)));
    }

    // =========================================
    // Invalid filter combinations
    // =========================================

    @Test
    void shouldRejectCombinedFilters()
            throws Exception {

        mockMvc.perform(get(BASE)
                .param("symbol", "AAPL")
                .param("anomalyType", "PRICE_SPIKE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }
    // =========================================
    // Incident detail tests
    // =========================================

    @Test
    void shouldReturnIncidentIdentity()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.incidentId")
                        .value(incidentA.incidentId().toString()))
                .andExpect(jsonPath("$.data.symbol")
                        .value("AAPL"));
    }

    @Test
    void shouldReturnCompletedIncidentStatus()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status")
                        .value("COMPLETED"));
    }

    @Test
    void shouldReturnCaptureWindow()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.captureStart")
                        .value(START.minusSeconds(60).toString()))
                .andExpect(jsonPath("$.data.captureEnd")
                        .value(START.plusSeconds(60).toString()));
    }

    @Test
    void shouldReturnTriggerDetails()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trigger.anomalyId")
                        .value(incidentA.trigger()
                                .anomalyId().toString()))
                .andExpect(jsonPath("$.data.trigger.type")
                        .value("HIGH_LATENCY"))
                .andExpect(jsonPath("$.data.trigger.severity")
                        .value("CRITICAL"))
                .andExpect(jsonPath("$.data.trigger.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.trigger.detectedAt")
                        .value(START.toString()))
                .andExpect(jsonPath("$.data.trigger.description")
                        .value("Integration test incident"));
    }

    @Test
    void shouldPreserveTriggerMetadata()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trigger.metadata.source")
                        .value("integration-test"))
                .andExpect(jsonPath("$.data.trigger.metadata.tradeId")
                        .value(incidentA.incidentId() + "-2"));
    }

    @Test
    void shouldReturnAllRecordedEvents()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eventCount")
                        .value(3))
                .andExpect(jsonPath("$.data.events.length()")
                        .value(3));
    }

    @Test
    void shouldPreserveRecordedEventOrdering()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events[0].sequence")
                        .value(1))
                .andExpect(jsonPath("$.data.events[1].sequence")
                        .value(2))
                .andExpect(jsonPath("$.data.events[2].sequence")
                        .value(3));
    }

    @Test
    void shouldReturnRecordedMarketEventData()
            throws Exception {

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events[1].event.symbol")
                        .value("AAPL"))
                .andExpect(jsonPath("$.data.events[1].event.exchange")
                        .value("V"))
                .andExpect(jsonPath("$.data.events[1].event.tradeId")
                        .value(incidentA.incidentId() + "-2"))
                .andExpect(jsonPath("$.data.events[1].event.price")
                        .value(195.0))
                .andExpect(jsonPath("$.data.events[1].event.quantity")
                        .value(20.0))
                .andExpect(jsonPath("$.data.events[1].event.notionalValue")
                        .value(3900.0))
                .andExpect(jsonPath("$.data.events[1].event.observedDelayMillis")
                        .value(2500));
    }

    @Test
    void shouldPreserveRecordedEventTimestamps()
            throws Exception {

        Instant receivedTime = START.plusMillis(2500);

        mockMvc.perform(get(BASE + "/"
                + incidentA.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.events[1].recordedAt")
                        .value(receivedTime.toString()))
                .andExpect(jsonPath("$.data.events[1].event.eventTime")
                        .value(START.toString()))
                .andExpect(jsonPath("$.data.events[1].event.receivedTime")
                        .value(receivedTime.toString()));
    }

    @Test
    void shouldReturnFailedIncident()
            throws Exception {

        MarketIncident failedIncident = persistIncident(
                IncidentTestFixtures.failedIncident(
                        "AAPL",
                        AnomalyType.HIGH_LATENCY,
                        START.plusSeconds(1800)));

        mockMvc.perform(get(BASE + "/"
                + failedIncident.incidentId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.incidentId")
                        .value(failedIncident.incidentId().toString()))
                .andExpect(jsonPath("$.data.status")
                        .value("FAILED"));
    }

    @Test
    void shouldReturnNotFoundForMissingIncident()
            throws Exception {

        UUID missingIncidentId = UUID.randomUUID();

        mockMvc.perform(get(BASE + "/"
                + missingIncidentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404))
                .andExpect(jsonPath("$.errorCode")
                        .value("INCIDENT_NOT_FOUND"));
    }
        // =========================================
    // Invalid request integration tests
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "101", "abc"})
    void shouldRejectInvalidLimit(String limit)
            throws Exception {

        mockMvc.perform(get(BASE)
                        .param("limit", limit))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldRejectUnsupportedSymbol()
            throws Exception {

        mockMvc.perform(get(BASE)
                        .param("symbol", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("UNSUPPORTED_SYMBOL"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "", "   "})
    void shouldRejectInvalidAnomalyType(String anomalyType)
            throws Exception {

        mockMvc.perform(get(BASE)
                        .param("anomalyType", anomalyType))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldRejectMalformedIncidentId()
            throws Exception {

        mockMvc.perform(get(BASE + "/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"));
    }

    @Test
    void shouldReturnStructuredProblemResponse()
            throws Exception {

        mockMvc.perform(get(BASE)
                        .param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type")
                        .exists())
                .andExpect(jsonPath("$.title")
                        .exists())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.detail")
                        .exists())
                .andExpect(jsonPath("$.instance")
                        .value(BASE))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.timestamp")
                        .exists())
                .andExpect(jsonPath("$.stackTrace")
                        .doesNotExist())
                .andExpect(jsonPath("$.exception")
                        .doesNotExist());
    }
}