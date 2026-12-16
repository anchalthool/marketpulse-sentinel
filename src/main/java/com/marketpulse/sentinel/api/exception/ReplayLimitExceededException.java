package com.marketpulse.sentinel.api.exception;

public class ReplayLimitExceededException
        extends RuntimeException {

    public ReplayLimitExceededException(String message) {
        super(message);
    }
}