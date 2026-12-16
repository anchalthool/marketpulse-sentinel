package com.marketpulse.sentinel.replay;

import java.util.Objects;

public record ReplayReport(

        ReplayResult execution,

        AnomalyComparisonResult comparison

) {

    public ReplayReport {

        Objects.requireNonNull(execution);

        Objects.requireNonNull(comparison);

        if (!execution.originalTrigger().equals(
                comparison.originalAnomaly())) {

            throw new IllegalArgumentException(
                    "Comparison does not belong to replay"
            );
        }
    }

    public boolean isSuccessful() {

        return execution.status()
                == ReplayStatus.COMPLETED;
    }

    public boolean isReproduced() {

        return isSuccessful()
                && comparison.isReproduced();
    }

    public boolean isExactMatch() {

        return isSuccessful()
                && comparison.isExactMatch();
    }
}