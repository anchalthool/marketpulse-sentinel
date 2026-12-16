package com.marketpulse.sentinel.api.exception;

public class InvalidRequestException
        extends IllegalArgumentException {

    public InvalidRequestException(String message) {

        super(message);
    }
}