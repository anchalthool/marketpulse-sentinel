package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record AnomalyComparisonResult(

        MarketAnomaly originalAnomaly,

        Optional<ReplayedAnomaly> matchedAnomaly,

        AnomalyMatchLevel matchLevel,

        List<String> differences,

        int candidateCount

) {

    public AnomalyComparisonResult {

        Objects.requireNonNull(originalAnomaly);

        Objects.requireNonNull(matchedAnomaly);

        Objects.requireNonNull(matchLevel);

        differences = List.copyOf(differences);

        if (candidateCount < 0) {

            throw new IllegalArgumentException(
                    "Candidate count cannot be negative"
            );
        }

        if (matchLevel == AnomalyMatchLevel.NOT_REPRODUCED
                && matchedAnomaly.isPresent()) {

            throw new IllegalArgumentException(
                    "Unmatched result cannot contain a match"
            );
        }

        if (matchLevel != AnomalyMatchLevel.NOT_REPRODUCED
                && matchedAnomaly.isEmpty()) {

            throw new IllegalArgumentException(
                    "Matched result requires an anomaly"
            );
        }
    }

    public boolean isExactMatch() {

        return matchLevel == AnomalyMatchLevel.EXACT_MATCH;
    }

    public boolean isReproduced() {

        return matchLevel == AnomalyMatchLevel.EXACT_MATCH
                || matchLevel == AnomalyMatchLevel.PARTIAL_MATCH;
    }
}