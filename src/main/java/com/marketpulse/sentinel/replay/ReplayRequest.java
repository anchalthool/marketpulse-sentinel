package com.marketpulse.sentinel.replay;

import java.util.Objects;
import java.util.UUID;

public record ReplayRequest(

    UUID incidentId,

    ReplayMode mode,

    double speedMultiplier

) {

    public ReplayRequest {

        Objects.requireNonNull(
            incidentId, "Incident ID is required"
        );

        Objects.requireNonNull(
            mode, "Replay mode is required"
        );

        if (!Double.isFinite(speedMultiplier)
                || speedMultiplier <= 0) {

            throw new IllegalArgumentException(
                "Speed must be finite and positive"
            );
        }

        if (mode == ReplayMode.ACCELERATED
                && speedMultiplier <= 1.0) {

            throw new IllegalArgumentException(
                "Accelerated replay requires speed > 1"
            );
        }

        if (mode != ReplayMode.ACCELERATED
                && speedMultiplier != 1.0) {

            throw new IllegalArgumentException(
                "Speed multiplier must be 1 for this mode"
            );
        }
    }

    public static ReplayRequest instant(
            UUID incidentId) {

        return new ReplayRequest(
            incidentId,
            ReplayMode.INSTANT,
            1.0
        );
    }

    public static ReplayRequest realTime(
            UUID incidentId) {

        return new ReplayRequest(
            incidentId,
            ReplayMode.REAL_TIME,
            1.0
        );
    }

    public static ReplayRequest accelerated(
            UUID incidentId,
            double speed) {

        return new ReplayRequest(
            incidentId,
            ReplayMode.ACCELERATED,
            speed
        );
    }
}