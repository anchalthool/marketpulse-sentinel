package com.marketpulse.sentinel.service;

import com.marketpulse.sentinel.api.dto.ReplayRequestDto;
import com.marketpulse.sentinel.replay.ReplayMode;
import com.marketpulse.sentinel.replay.ReplayRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ReplayRequestValidatorTest {

    private ReplayRequestValidator validator;

    private UUID incidentId;

    @BeforeEach
    void setUp() {
        validator = new ReplayRequestValidator();
        incidentId = UUID.randomUUID();
    }

    @Test
    void shouldAcceptInstantReplay() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("INSTANT", null)
                );

        assertEquals(incidentId, result.incidentId());
        assertEquals(ReplayMode.INSTANT, result.mode());
    }

    @Test
    void shouldAcceptRealTimeReplay() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("REAL_TIME", null)
                );

        assertEquals(ReplayMode.REAL_TIME, result.mode());
        assertEquals(1.0, result.speedMultiplier());
    }

    @Test
    void shouldAcceptExplicitRealTimeMultiplier() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("REAL_TIME", 1.0)
                );

        assertEquals(1.0, result.speedMultiplier());
    }

    @Test
    void shouldAcceptAcceleratedReplay() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("ACCELERATED", 10.0)
                );

        assertEquals(ReplayMode.ACCELERATED, result.mode());
        assertEquals(10.0, result.speedMultiplier());
    }

    @Test
    void shouldNormalizeLowercaseMode() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("instant", null)
                );

        assertEquals(ReplayMode.INSTANT, result.mode());
    }

    @Test
    void shouldTrimModeWhitespace() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("  INSTANT  ", null)
                );

        assertEquals(ReplayMode.INSTANT, result.mode());
    }

    @Test
    void shouldAcceptMaximumMultiplier() {

        ReplayRequest result =
                validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto("ACCELERATED", 100.0)
                );

        assertEquals(100.0, result.speedMultiplier());
    }

    @Test
    void shouldRejectNullIncidentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateAndConvert(
                        null,
                        new ReplayRequestDto("INSTANT", null)
                )
        );
    }

    @Test
    void shouldRejectNullRequest() {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateAndConvert(
                        incidentId,
                        null
                )
        );
    }

    @Test
    void shouldRejectNullMode() {
        assertInvalid(null, null);
    }

    @Test
    void shouldRejectBlankMode() {
        assertInvalid("   ", null);
    }

    @Test
    void shouldRejectUnsupportedMode() {
        assertInvalid("FAST", null);
    }

    @Test
    void shouldRejectMissingAcceleratedMultiplier() {
        assertInvalid("ACCELERATED", null);
    }

    @Test
    void shouldRejectNegativeMultiplier() {
        assertInvalid("ACCELERATED", -5.0);
    }

    @Test
    void shouldRejectZeroMultiplier() {
        assertInvalid("ACCELERATED", 0.0);
    }

    @Test
    void shouldRejectMultiplierEqualToOne() {
        assertInvalid("ACCELERATED", 1.0);
    }

    @Test
    void shouldRejectMultiplierBelowOne() {
        assertInvalid("ACCELERATED", 0.5);
    }

    @Test
    void shouldRejectExcessiveMultiplier() {
        assertInvalid("ACCELERATED", 101.0);
    }

    @Test
    void shouldRejectNaNMultiplier() {
        assertInvalid("ACCELERATED", Double.NaN);
    }

    @Test
    void shouldRejectInfiniteMultiplier() {
        assertInvalid(
                "ACCELERATED",
                Double.POSITIVE_INFINITY
        );
    }

    @Test
    void shouldRejectInstantWithMultiplier() {
        assertInvalid("INSTANT", 10.0);
    }

    @Test
    void shouldRejectInvalidRealTimeMultiplier() {
        assertInvalid("REAL_TIME", 2.0);
    }

    private void assertInvalid(
            String mode,
            Double multiplier
    ) {

        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validateAndConvert(
                        incidentId,
                        new ReplayRequestDto(mode, multiplier)
                )
        );
    }
}