package com.marketpulse.sentinel.api.exception;

public class InvalidReplayRequestException
        extends IllegalArgumentException {

    public InvalidReplayRequestException(String message) {

        super(message);
    }
}