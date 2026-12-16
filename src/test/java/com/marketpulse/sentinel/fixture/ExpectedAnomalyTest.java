package com.marketpulse.sentinel.fixture;

import com.marketpulse.sentinel.anomaly.*;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.fixture.FixtureTestData.*;

class ExpectedAnomalyTest {

    @Test
    void createsValidAnomaly() {

        ExpectedAnomaly anomaly = expectedLatency();

        assertEquals(2, anomaly.eventSequence());

        assertEquals(
                AnomalyType.HIGH_LATENCY,
                anomaly.type()
        );

        assertEquals(
                AnomalySeverity.CRITICAL,
                anomaly.severity()
        );

        assertEquals("AAPL", anomaly.symbol());
    }

    @Test
    void rejectsNegativeSequence() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ExpectedAnomaly(
                        -1,
                        AnomalyType.HIGH_LATENCY,
                        AnomalySeverity.CRITICAL,
                        "AAPL",
                        Map.of()
                )
        );
    }

    @Test
    void rejectsNullType() {

        assertThrows(
                NullPointerException.class,
                () -> new ExpectedAnomaly(
                        1,
                        null,
                        AnomalySeverity.CRITICAL,
                        "AAPL",
                        Map.of()
                )
        );
    }

    @Test
    void rejectsNullSeverity() {

        assertThrows(
                NullPointerException.class,
                () -> new ExpectedAnomaly(
                        1,
                        AnomalyType.HIGH_LATENCY,
                        null,
                        "AAPL",
                        Map.of()
                )
        );
    }

    @Test
    void rejectsNullSymbol() {

        assertThrows(
                NullPointerException.class,
                () -> new ExpectedAnomaly(
                        1,
                        AnomalyType.HIGH_LATENCY,
                        AnomalySeverity.CRITICAL,
                        null,
                        Map.of()
                )
        );
    }

    @Test
    void defensivelyCopiesMetadata() {

        Map<String, String> metadata =
                new HashMap<>();

        metadata.put("tradeId", "T1");

        ExpectedAnomaly anomaly =
                new ExpectedAnomaly(
                        1,
                        AnomalyType.HIGH_LATENCY,
                        AnomalySeverity.CRITICAL,
                        "AAPL",
                        metadata
                );

        metadata.put("tradeId", "CHANGED");

        assertEquals(
                "T1",
                anomaly.metadata().get("tradeId")
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> anomaly.metadata()
                        .put("newKey", "value")
        );
    }

    @Test
    void supportsEqualityAndHashing() {

        ExpectedAnomaly first = expectedLatency();

        ExpectedAnomaly second = expectedLatency();

        assertEquals(first, second);

        assertEquals(
                first.hashCode(),
                second.hashCode()
        );

        Map<ExpectedAnomaly, Integer> counts =
                new HashMap<>();

        counts.put(first, 1);

        counts.merge(second, 1, Integer::sum);

        assertEquals(1, counts.size());

        assertEquals(
                2,
                counts.get(first).intValue()
        );
    }
}