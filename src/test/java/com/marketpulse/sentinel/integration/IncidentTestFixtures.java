package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.anomaly.AnomalyType;
import com.marketpulse.sentinel.anomaly.AnomalySeverity;
import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import com.marketpulse.sentinel.incident.IncidentStatus;
import com.marketpulse.sentinel.incident.MarketIncident;
import com.marketpulse.sentinel.incident.RecordedEvent;

import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class IncidentTestFixtures {

    private IncidentTestFixtures() {
    }

    static MarketIncident completedIncident(
            String symbol,
            AnomalyType anomalyType,
            Instant triggerTime
    ) {

        return createIncident(
                symbol,
                anomalyType,
                triggerTime,
                IncidentStatus.COMPLETED
        );
    }

    static MarketIncident failedIncident(
            String symbol,
            AnomalyType anomalyType,
            Instant triggerTime
    ) {

        return createIncident(
                symbol,
                anomalyType,
                triggerTime,
                IncidentStatus.FAILED
        );
    }

    private static MarketIncident createIncident(
            String symbol,
            AnomalyType anomalyType,
            Instant triggerTime,
            IncidentStatus status
    ) {

        UUID incidentId = UUID.randomUUID();

        Instant captureStart =
                triggerTime.minusSeconds(60);

        Instant captureEnd =
                triggerTime.plusSeconds(60);

        MarketAnomaly trigger = new MarketAnomaly(
                UUID.randomUUID(),
                anomalyType,
                AnomalySeverity.CRITICAL,
                symbol,
                triggerTime,
                "Integration test incident",
                Map.of(
                        "source", "integration-test",
                        "tradeId", incidentId + "-2"
                )
        );

        List<RecordedEvent> events = List.of(

                createRecordedEvent(
                        incidentId,
                        symbol,
                        1L,
                        "190.00",
                        "10",
                        triggerTime.minusSeconds(30),
                        25L
                ),

                createRecordedEvent(
                        incidentId,
                        symbol,
                        2L,
                        "195.00",
                        "20",
                        triggerTime,
                        2500L
                ),

                createRecordedEvent(
                        incidentId,
                        symbol,
                        3L,
                        "192.00",
                        "30",
                        triggerTime.plusSeconds(30),
                        25L
                )
        );

        return new MarketIncident(
                incidentId,
                symbol,
                trigger,
                status,
                captureStart,
                captureEnd,
                events
        );
    }

    private static RecordedEvent createRecordedEvent(
            UUID incidentId,
            String symbol,
            long sequence,
            String price,
            String quantity,
            Instant eventTime,
            long delayMillis
    ) {

        Instant receivedTime =
                eventTime.plusMillis(delayMillis);

        MarketEvent event = new MarketEvent(
                "V",
                symbol,
                incidentId + "-" + sequence,
                new BigDecimal(price),
                new BigDecimal(quantity),
                eventTime,
                receivedTime
        );

        return new RecordedEvent(
                sequence,
                event,
                receivedTime
        );
    }
}