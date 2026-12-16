package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.api.exception.InvalidReplayRequestException;

import com.marketpulse.sentinel.replay.ReplayMode;
import com.marketpulse.sentinel.replay.ReplayRequest;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.UUID;

@Component
public class ReplayRequestValidator {

    public static final double MAX_SPEED_MULTIPLIER = 100.0;

    public ReplayRequest validateAndConvert(
            UUID incidentId,
            ReplayRequestDto request
    ) {

        if (incidentId == null) {

            throw new InvalidReplayRequestException(
                    "Incident ID is required"
            );
        }

        if (request == null) {

            throw new InvalidReplayRequestException(
                    "Replay request is required"
            );
        }

        ReplayMode mode = parseMode(request.mode());

        Double speed = request.speedMultiplier();

        if (speed != null &&
                (!Double.isFinite(speed)
                        || speed <= 0
                        || speed > MAX_SPEED_MULTIPLIER)) {

            throw new InvalidReplayRequestException(
                    "Speed multiplier must be positive, finite "
                            + "and cannot exceed 100"
            );
        }

        return switch (mode) {

            case INSTANT -> {

                if (speed != null) {

                    throw new InvalidReplayRequestException(
                            "Instant replay does not accept "
                                    + "a speed multiplier"
                    );
                }

                yield ReplayRequest.instant(incidentId);
            }

            case REAL_TIME -> {

                if (speed != null && speed != 1.0) {

                    throw new InvalidReplayRequestException(
                            "Real-time replay requires "
                                    + "a speed multiplier of 1"
                    );
                }

                yield ReplayRequest.realTime(incidentId);
            }

            case ACCELERATED -> {

                if (speed == null || speed <= 1.0) {

                    throw new InvalidReplayRequestException(
                            "Accelerated replay requires "
                                    + "a speed multiplier greater than 1"
                    );
                }

                yield ReplayRequest.accelerated(
                        incidentId,
                        speed
                );
            }
        };
    }

    private ReplayMode parseMode(String mode) {

        if (mode == null || mode.isBlank()) {

            throw new InvalidReplayRequestException(
                    "Replay mode is required"
            );
        }

        try {

            return ReplayMode.valueOf(
                    mode.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {

            throw new InvalidReplayRequestException(
                    "Unsupported replay mode"
            );
        }
    }
}