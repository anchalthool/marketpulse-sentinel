package com.marketpulse.sentinel.api.exception;

public class AnalyticsNotFoundException
        extends RuntimeException {

    public AnalyticsNotFoundException() {

        super("Analytics are not available for this symbol.");
    }
}