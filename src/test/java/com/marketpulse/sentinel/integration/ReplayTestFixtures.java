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

final class ReplayTestFixtures {

    private ReplayTestFixtures() {
    }

    static MarketIncident highLatencyIncident() {

        UUID incidentId = UUID.randomUUID();

        String symbol = "AAPL";

        Instant start = Instant.parse("2099-01-05T15:00:00Z");

        List<RecordedEvent> events = List.of(

                createEvent(
                        incidentId, symbol, 1,
                        "190.00", "10",
                        start, 25),

                createEvent(
                        incidentId, symbol, 2,
                        "190.10", "15",
                        start.plusSeconds(1), 30),

                createEvent(
                        incidentId, symbol, 3,
                        "190.20", "20",
                        start.plusSeconds(2), 2500),

                createEvent(
                        incidentId, symbol, 4,
                        "190.30", "25",
                        start.plusSeconds(5), 35),

                createEvent(
                        incidentId, symbol, 5,
                        "190.40", "30",
                        start.plusSeconds(6), 25));

        RecordedEvent triggeringEvent = events.get(2);

        MarketAnomaly trigger = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                symbol,
                triggeringEvent.recordedAt(),
                "Critical market data latency",
                Map.of(
                        "tradeId",
                        triggeringEvent.event().tradeId(),
                        "delayMillis",
                        "2500"));

        return new MarketIncident(
                incidentId,
                symbol,
                trigger,
                IncidentStatus.COMPLETED,
                start.minusSeconds(1),
                start.plusSeconds(7),
                events);
    }

    private static RecordedEvent createEvent(
            UUID incidentId,
            String symbol,
            long sequence,
            String price,
            String quantity,
            Instant eventTime,
            long delayMillis) {

        Instant receivedTime = eventTime.plusMillis(delayMillis);

        MarketEvent event = new MarketEvent(
                "V",
                symbol,
                incidentId + "-" + sequence,
                new BigDecimal(price),
                new BigDecimal(quantity),
                eventTime,
                receivedTime);

        return new RecordedEvent(
                sequence,
                event,
                receivedTime);
    }

    static MarketIncident longDurationIncident() {

        UUID incidentId = UUID.randomUUID();

        String symbol = "AAPL";

        Instant start = Instant.parse("2099-01-05T17:00:00Z");

        List<RecordedEvent> events = List.of(

                createEvent(
                        incidentId, symbol, 1,
                        "190.00", "10",
                        start, 25),

                createEvent(
                        incidentId, symbol, 2,
                        "190.10", "20",
                        start.plusSeconds(30), 2500),

                createEvent(
                        incidentId, symbol, 3,
                        "190.20", "30",
                        start.plusSeconds(60), 25));

        RecordedEvent triggeringEvent = events.get(1);

        MarketAnomaly trigger = new MarketAnomaly(
                UUID.randomUUID(),
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                symbol,
                triggeringEvent.recordedAt(),
                "Critical market data latency",
                Map.of(
                        "tradeId",
                        triggeringEvent.event().tradeId(),
                        "delayMillis",
                        "2500"));

        return new MarketIncident(
                incidentId,
                symbol,
                trigger,
                IncidentStatus.COMPLETED,
                start.minusSeconds(1),
                start.plusSeconds(61),
                events);
    }
}