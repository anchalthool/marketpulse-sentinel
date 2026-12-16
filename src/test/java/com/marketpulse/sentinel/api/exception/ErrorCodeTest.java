package com.marketpulse.sentinel.api.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ErrorCodeTest {

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void shouldHaveValidErrorMetadata(ErrorCode errorCode) {

        assertNotNull(errorCode.getStatus());

        assertNotNull(errorCode.getTitle());

        assertFalse(errorCode.getTitle().isBlank());

        assertNotNull(errorCode.getType());

        assertTrue(errorCode.getType().isAbsolute());

        assertTrue(errorCode.getStatus().isError());
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void shouldGenerateConsistentProblemType(ErrorCode errorCode) {

        String expected =
                "urn:marketpulse:error:"
                        + errorCode.name()
                        .toLowerCase(Locale.ROOT)
                        .replace('_', '-');

        assertEquals(
                expected,
                errorCode.getType().toString()
        );
    }

    @Test
    void shouldHaveUniqueProblemTypes() {

        Set<String> types = new HashSet<>();

        for (ErrorCode errorCode : ErrorCode.values()) {

            assertTrue(
                    types.add(errorCode.getType().toString()),
                    "Duplicate problem type: " + errorCode
            );
        }
    }

    @Test
    void shouldHaveCorrectReplayStatusCodes() {

        assertEquals(
                400,
                ErrorCode.INVALID_REPLAY_REQUEST
                        .getStatus().value()
        );

        assertEquals(
                404,
                ErrorCode.INCIDENT_NOT_FOUND
                        .getStatus().value()
        );

        assertEquals(
                409,
                ErrorCode.INCIDENT_NOT_COMPLETED
                        .getStatus().value()
        );

        assertEquals(
                422,
                ErrorCode.REPLAY_LIMIT_EXCEEDED
                        .getStatus().value()
        );

        assertEquals(
                429,
                ErrorCode.REPLAY_CAPACITY_EXCEEDED
                        .getStatus().value()
        );
    }

    @Test
    void shouldHaveCorrectDatabaseStatusCodes() {

        assertEquals(
                500,
                ErrorCode.DATABASE_ERROR
                        .getStatus().value()
        );

        assertEquals(
                503,
                ErrorCode.DATABASE_UNAVAILABLE
                        .getStatus().value()
        );
    }
}