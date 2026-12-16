package com.marketpulse.sentinel.api.exception;

public class ReplayCapacityExceededException
        extends RuntimeException {

    public ReplayCapacityExceededException(String message) {
        super(message);
    }
}