package com.marketpulse.sentinel.api.exception;

import org.springframework.http.HttpStatus;

import java.net.URI;
import java.util.Locale;

public enum ErrorCode {

    UNSUPPORTED_SYMBOL(
            HttpStatus.BAD_REQUEST,
            "Unsupported Symbol"
    ),

    INVALID_REQUEST(
            HttpStatus.BAD_REQUEST,
            "Invalid Request"
    ),

    VALIDATION_FAILED(
            HttpStatus.BAD_REQUEST,
            "Validation Failed"
    ),

    MALFORMED_JSON(
            HttpStatus.BAD_REQUEST,
            "Malformed JSON"
    ),

    INVALID_REPLAY_REQUEST(
            HttpStatus.BAD_REQUEST,
            "Invalid Replay Request"
    ),

    INCIDENT_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Incident Not Found"
    ),

    ANALYTICS_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Analytics Not Found"
    ),

    RESOURCE_NOT_FOUND(
            HttpStatus.NOT_FOUND,
            "Resource Not Found"
    ),

    METHOD_NOT_ALLOWED(
            HttpStatus.METHOD_NOT_ALLOWED,
            "Method Not Allowed"
    ),

    INCIDENT_NOT_COMPLETED(
            HttpStatus.CONFLICT,
            "Incident Not Completed"
    ),

    UNSUPPORTED_MEDIA_TYPE(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE,
            "Unsupported Media Type"
    ),

    REPLAY_LIMIT_EXCEEDED(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Replay Limit Exceeded"
    ),

    REPLAY_CAPACITY_EXCEEDED(
            HttpStatus.TOO_MANY_REQUESTS,
            "Replay Capacity Exceeded"
    ),

    DATABASE_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Database Error"
    ),

    INTERNAL_ERROR(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Internal Server Error"
    ),

    DATABASE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Database Unavailable"
    );

    private final HttpStatus status;

    private final String title;

    ErrorCode(HttpStatus status, String title) {

        this.status = status;
        this.title = title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTitle() {
        return title;
    }

    public URI getType() {

        String identifier = name()
                .toLowerCase(Locale.ROOT)
                .replace('_', '-');

        return URI.create(
                "urn:marketpulse:error:" + identifier
        );
    }
}