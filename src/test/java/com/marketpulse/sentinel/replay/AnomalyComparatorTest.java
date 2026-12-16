package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.*;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static com.marketpulse.sentinel.replay.ReplayTestFixtures.*;

class AnomalyComparatorTest {

    private AnomalyComparisonResult compare(
            ReplayedAnomaly... anomalies) {

        return new AnomalyComparator()
                .compare(result(trigger(), anomalies));
    }

    private MarketAnomaly changed(
            Map<String, String> metadata) {

        return anomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.CRITICAL,
                metadata
        );
    }

    @Test
    void exactMatch() {

        assertEquals(
                AnomalyMatchLevel.EXACT_MATCH,
                compare(replayed(2, trigger())).matchLevel()
        );
    }

    @Test
    void noCandidates() {

        assertEquals(
                AnomalyMatchLevel.NOT_REPRODUCED,
                compare().matchLevel()
        );
    }

    @Test
    void wrongType() {

        MarketAnomaly wrong = anomaly(
                AnomalyType.DUPLICATE_TRADE,
                AnomalySeverity.CRITICAL,
                trigger().metadata()
        );

        assertEquals(
                AnomalyMatchLevel.NOT_REPRODUCED,
                compare(replayed(2, wrong)).matchLevel()
        );
    }

    @Test
    void differentTrade() {

        assertEquals(
                AnomalyMatchLevel.TYPE_MATCH_ONLY,
                compare(replayed(
                        2,
                        changed(Map.of("tradeId", "OTHER"))
                )).matchLevel()
        );
    }

    @Test
    void missingIdentity() {

        assertFalse(
                compare(replayed(2, changed(Map.of())))
                        .isReproduced()
        );
    }

    @Test
    void differentSeverity() {

        MarketAnomaly warning = anomaly(
                AnomalyType.HIGH_LATENCY,
                AnomalySeverity.WARNING,
                trigger().metadata()
        );

        assertEquals(
                AnomalyMatchLevel.PARTIAL_MATCH,
                compare(replayed(2, warning)).matchLevel()
        );
    }

    @Test
    void differentMetadata() {

        Map<String, String> metadata =
                new HashMap<>(trigger().metadata());

        metadata.put("observedDelayMillis", "3000");

        assertEquals(
                AnomalyMatchLevel.PARTIAL_MATCH,
                compare(replayed(2, changed(metadata)))
                        .matchLevel()
        );
    }

    @Test
    void prefersExact() {

        AnomalyComparisonResult comparison = compare(
                replayed(2, changed(Map.of())),
                replayed(4, trigger())
        );

        assertEquals(
                4,
                comparison.matchedAnomaly()
                        .orElseThrow()
                        .eventSequence()
        );
    }

    @Test
    void tiesUseEarliestSequence() {

        AnomalyComparisonResult comparison = compare(
                replayed(5, trigger()),
                replayed(2, trigger())
        );

        assertEquals(
                2,
                comparison.matchedAnomaly()
                        .orElseThrow()
                        .eventSequence()
        );
    }

    @Test
    void countsCandidates() {

        assertEquals(
                2,
                compare(
                        replayed(2, trigger()),
                        replayed(3, trigger())
                ).candidateCount()
        );
    }
}