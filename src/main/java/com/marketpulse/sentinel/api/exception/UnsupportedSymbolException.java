package com.marketpulse.sentinel.api.exception;

public class UnsupportedSymbolException
        extends IllegalArgumentException {

    public UnsupportedSymbolException() {

        super("The requested symbol is not supported.");
    }
}