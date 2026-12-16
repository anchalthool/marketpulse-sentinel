package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;

import com.marketpulse.sentinel.api.dto.MarketMetricsResponse;
import com.marketpulse.sentinel.api.dto.PersistenceMetricsResponse;
import com.marketpulse.sentinel.api.dto.MetricsResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetricsServiceTest {

    private MarketMetrics marketMetrics;
    private PersistenceMetrics persistenceMetrics;
    private MetricsService service;

    @BeforeEach
    void setUp() {

        marketMetrics = new MarketMetrics();

        persistenceMetrics = new PersistenceMetrics();

        service = new MetricsService(
                marketMetrics,
                persistenceMetrics
        );
    }

    @Test
    void shouldReturnZeroInitialMarketMetrics() {

        MarketMetricsResponse response =
                service.getMarketMetrics();

        assertEquals(0, response.received());
        assertEquals(0, response.published());
        assertEquals(0, response.processed());
        assertEquals(0, response.rejected());
        assertEquals(0, response.failed());
    }

    @Test
    void shouldReturnZeroInitialPersistenceMetrics() {

        PersistenceMetricsResponse response =
                service.getPersistenceMetrics();

        assertEquals(0, response.inserted());
        assertEquals(0, response.duplicates());
        assertEquals(0, response.unknown());
        assertEquals(0, response.rejected());
        assertEquals(0, response.failed());
        assertEquals(0, response.batches());
    }

    @Test
    void shouldHandleZeroReceivedEvents() {

        assertEquals(
                0.0,
                service.getMarketMetrics().rejectionRate(),
                0.000001
        );
    }

    @Test
    void shouldReturnUpdatedMarketCounters() {

        marketMetrics.recordReceived();
        marketMetrics.recordPublished();
        marketMetrics.recordProcessed();

        MarketMetricsResponse response =
                service.getMarketMetrics();

        assertEquals(1, response.received());
        assertEquals(1, response.published());
        assertEquals(1, response.processed());
    }

    @Test
    void shouldCalculateRejectionRate() {

        for (int i = 0; i < 100; i++) {
            marketMetrics.recordReceived();
        }

        for (int i = 0; i < 5; i++) {
            marketMetrics.recordRejected();
        }

        assertEquals(
                5.0,
                service.getMarketMetrics().rejectionRate(),
                0.000001
        );
    }

    @Test
    void shouldReturnProcessingFailures() {

        marketMetrics.recordFailed();
        marketMetrics.recordFailed();

        assertEquals(
                2,
                service.getMarketMetrics().failed()
        );
    }

    @Test
    void shouldReturnUpdatedPersistenceCounters() {

        persistenceMetrics.recordInserted(500);
        persistenceMetrics.recordDuplicate();
        persistenceMetrics.recordUnknown();
        persistenceMetrics.recordRejected();
        persistenceMetrics.recordFailed(3);
        persistenceMetrics.recordBatch();

        PersistenceMetricsResponse response =
                service.getPersistenceMetrics();

        assertEquals(500, response.inserted());
        assertEquals(1, response.duplicates());
        assertEquals(1, response.unknown());
        assertEquals(1, response.rejected());
        assertEquals(3, response.failed());
        assertEquals(1, response.batches());
    }

    @Test
    void shouldReturnCombinedMetrics() {

        marketMetrics.recordReceived();
        persistenceMetrics.recordInserted(10);

        MetricsResponse response = service.getMetrics();

        assertEquals(1, response.market().received());

        assertEquals(10, response.persistence().inserted());
    }

    @Test
    void shouldNotResetCountersAfterReading() {

        marketMetrics.recordReceived();

        service.getMetrics();
        service.getMetrics();

        assertEquals(
                1,
                service.getMetrics().market().received()
        );
    }

    @Test
    void shouldPreservePreviousSnapshot() {

        marketMetrics.recordReceived();

        MetricsResponse first = service.getMetrics();

        marketMetrics.recordReceived();

        MetricsResponse second = service.getMetrics();

        assertEquals(1, first.market().received());
        assertEquals(2, second.market().received());
    }
}