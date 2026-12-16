package com.marketpulse.sentinel.api.exception;

public class IncidentNotCompletedException
        extends IllegalStateException {

    public IncidentNotCompletedException() {

        super("Only completed incidents can be replayed.");
    }
}