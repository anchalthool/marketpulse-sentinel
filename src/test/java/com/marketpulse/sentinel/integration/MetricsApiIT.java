package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class MetricsApiIT extends BaseIntegrationTest {

    private static final String BASE =
            "/api/v1/metrics";

    @Autowired
    private MarketMetrics marketMetrics;

    @Autowired
    private PersistenceMetrics persistenceMetrics;

    // =========================================
    // Response contract
    // =========================================

    @Test
    void shouldReturnStandardMetricsResponse()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.data.market").isMap())
                .andExpect(jsonPath("$.data.persistence").isMap());
    }

    @Test
    void shouldExposeAllMarketMetrics()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.received")
                        .isNumber())
                .andExpect(jsonPath("$.data.market.published")
                        .isNumber())
                .andExpect(jsonPath("$.data.market.processed")
                        .isNumber())
                .andExpect(jsonPath("$.data.market.rejected")
                        .isNumber())
                .andExpect(jsonPath("$.data.market.failed")
                        .isNumber())
                .andExpect(jsonPath("$.data.market.rejectionRate")
                        .isNumber());
    }

    @Test
    void shouldExposeAllPersistenceMetrics()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.persistence.inserted")
                        .isNumber())
                .andExpect(jsonPath("$.data.persistence.duplicates")
                        .isNumber())
                .andExpect(jsonPath("$.data.persistence.unknown")
                        .isNumber())
                .andExpect(jsonPath("$.data.persistence.rejected")
                        .isNumber())
                .andExpect(jsonPath("$.data.persistence.failed")
                        .isNumber())
                .andExpect(jsonPath("$.data.persistence.batches")
                        .isNumber());
    }

    // =========================================
    // Market counters
    // =========================================

    @Test
    void shouldReflectReceivedEvents()
            throws Exception {

        long before = marketMetrics.getReceived();

        for (int i = 0; i < 5; i++) {

            marketMetrics.recordReceived();
        }

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.received")
                        .value(before + 5));
    }

    @Test
    void shouldReflectPublishedEvents()
            throws Exception {

        long before = marketMetrics.getPublished();

        for (int i = 0; i < 3; i++) {

            marketMetrics.recordReceived();
            marketMetrics.recordPublished();
        }

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.published")
                        .value(before + 3));
    }

    @Test
    void shouldReflectProcessedEvents()
            throws Exception {

        long before = marketMetrics.getProcessed();

        for (int i = 0; i < 4; i++) {

            marketMetrics.recordReceived();
            marketMetrics.recordPublished();
            marketMetrics.recordProcessed();
        }

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.processed")
                        .value(before + 4));
    }

    @Test
    void shouldReflectRejectedEvents()
            throws Exception {

        long before = marketMetrics.getRejected();

        for (int i = 0; i < 2; i++) {

            marketMetrics.recordReceived();
            marketMetrics.recordRejected();
        }

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.rejected")
                        .value(before + 2));
    }

    @Test
    void shouldReflectFailedEvents()
            throws Exception {

        long before = marketMetrics.getFailed();

        marketMetrics.recordReceived();
        marketMetrics.recordPublished();
        marketMetrics.recordFailed();

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.failed")
                        .value(before + 1));
    }

    // =========================================
    // Derived metrics
    // =========================================

    @Test
    void shouldCalculateRejectionRate()
            throws Exception {

        for (int i = 0; i < 10; i++) {

            marketMetrics.recordReceived();

            if (i < 2) {

                marketMetrics.recordRejected();

            } else {

                marketMetrics.recordPublished();
            }
        }

        long received = marketMetrics.getReceived();

        long rejected = marketMetrics.getRejected();

        double expectedRate =
                received == 0
                        ? 0.0
                        : ((double) rejected / received) * 100.0;

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.rejectionRate")
                        .value(closeTo(
                                expectedRate,
                                0.000000001
                        )));
    }

    @Test
    void shouldReturnValidRejectionRateRange()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.rejectionRate")
                        .value(allOf(
                                greaterThanOrEqualTo(0.0),
                                lessThanOrEqualTo(100.0)
                        )));
    }

    // =========================================
    // Shared state verification
    // =========================================

    @Test
    void shouldReflectLatestMarketCounterValues()
            throws Exception {

        long before = marketMetrics.getReceived();

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.received")
                        .value(before));

        marketMetrics.recordReceived();

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.market.received")
                        .value(before + 1));
    }

    @Test
    void shouldMatchActualPersistenceCounters()
            throws Exception {

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.persistence.inserted")
                        .value(persistenceMetrics.getInserted()))
                .andExpect(jsonPath("$.data.persistence.duplicates")
                        .value(persistenceMetrics.getDuplicates()))
                .andExpect(jsonPath("$.data.persistence.unknown")
                        .value(persistenceMetrics.getUnknown()))
                .andExpect(jsonPath("$.data.persistence.rejected")
                        .value(persistenceMetrics.getRejected()))
                .andExpect(jsonPath("$.data.persistence.failed")
                        .value(persistenceMetrics.getFailed()))
                .andExpect(jsonPath("$.data.persistence.batches")
                        .value(persistenceMetrics.getBatches()));
    }
}