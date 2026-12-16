package com.marketpulse.sentinel.replay;

import com.marketpulse.sentinel.anomaly.MarketAnomaly;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

public class AnomalyComparator {

    private record Candidate(

            ReplayedAnomaly anomaly,

            AnomalyMatchLevel level,

            List<String> differences

    ) {
    }

    public AnomalyComparisonResult compare(
            ReplayResult replayResult) {

        Objects.requireNonNull(replayResult);

        MarketAnomaly original =
                replayResult.originalTrigger();

        Candidate bestCandidate = null;

        int candidateCount = 0;

        for (ReplayedAnomaly replayed :
                replayResult.detectedAnomalies()) {

            MarketAnomaly current =
                    replayed.anomaly();

            if (original.type() != current.type()) {

                continue;
            }

            if (!original.symbol().equals(
                    current.symbol())) {

                continue;
            }

            candidateCount++;

            Candidate candidate =
                    evaluate(original, replayed);

            if (bestCandidate == null
                    || isBetter(candidate, bestCandidate)) {

                bestCandidate = candidate;
            }
        }

        if (bestCandidate == null) {

            return new AnomalyComparisonResult(

                    original,

                    Optional.empty(),

                    AnomalyMatchLevel.NOT_REPRODUCED,

                    List.of(
                        "No anomaly with matching type and symbol"
                    ),

                    candidateCount
            );
        }

        return new AnomalyComparisonResult(

                original,

                Optional.of(bestCandidate.anomaly()),

                bestCandidate.level(),

                bestCandidate.differences(),

                candidateCount
        );
    }

    private Candidate evaluate(
            MarketAnomaly original,
            ReplayedAnomaly replayed) {

        MarketAnomaly current = replayed.anomaly();

        List<String> differences = new ArrayList<>();

        boolean sameSeverity =
                original.severity() == current.severity();

        if (!sameSeverity) {

            differences.add(
                    "Severity: expected "
                    + original.severity()
                    + ", actual "
                    + current.severity()
            );
        }

        compareMetadata(
                original.metadata(),
                current.metadata(),
                differences
        );

        boolean sameIdentity =
                matchesTradeIdentity(
                        original.metadata(),
                        current.metadata()
                );

        AnomalyMatchLevel level;

        if (sameIdentity && differences.isEmpty()) {

            level = AnomalyMatchLevel.EXACT_MATCH;

        } else if (sameIdentity) {

            level = AnomalyMatchLevel.PARTIAL_MATCH;

        } else {

            level = AnomalyMatchLevel.TYPE_MATCH_ONLY;

            differences.add(
                    "Original trade identity not established"
            );
        }

        return new Candidate(
                replayed,
                level,
                List.copyOf(differences)
        );
    }

    private boolean matchesTradeIdentity(
            Map<String, String> original,
            Map<String, String> replayed) {

        String originalTradeId =
                original.get("tradeId");

        String replayedTradeId =
                replayed.get("tradeId");

        if (originalTradeId == null
                || originalTradeId.isBlank()
                || !originalTradeId.equals(replayedTradeId)) {

            return false;
        }

        for (String key :
                List.of("exchange", "tradeDate")) {

            if (original.containsKey(key)
                    && !Objects.equals(
                            original.get(key),
                            replayed.get(key))) {

                return false;
            }
        }

        return true;
    }

    private void compareMetadata(
            Map<String, String> original,
            Map<String, String> replayed,
            List<String> differences) {

        Set<String> keys = new TreeSet<>();

        keys.addAll(original.keySet());

        keys.addAll(replayed.keySet());

        for (String key : keys) {

            String expected = original.get(key);

            String actual = replayed.get(key);

            if (!Objects.equals(expected, actual)) {

                differences.add(
                        "Metadata [" + key + "]"

                        + ": expected " + expected

                        + ", actual " + actual
                );
            }
        }
    }

    private boolean isBetter(
            Candidate candidate,
            Candidate currentBest) {

        int candidateRank = rank(candidate.level());

        int currentRank = rank(currentBest.level());

        if (candidateRank != currentRank) {

            return candidateRank > currentRank;
        }

        int candidateDifferences =
                candidate.differences().size();

        int currentDifferences =
                currentBest.differences().size();

        if (candidateDifferences != currentDifferences) {

            return candidateDifferences < currentDifferences;
        }

        return candidate.anomaly().eventSequence()
                < currentBest.anomaly().eventSequence();
    }

    private int rank(AnomalyMatchLevel level) {

        return switch (level) {

            case EXACT_MATCH -> 3;

            case PARTIAL_MATCH -> 2;

            case TYPE_MATCH_ONLY -> 1;

            case NOT_REPRODUCED -> 0;
        };
    }
}