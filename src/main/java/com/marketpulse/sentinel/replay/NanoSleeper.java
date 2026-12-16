package com.marketpulse.sentinel.replay;

@FunctionalInterface
public interface NanoSleeper {

    void sleep(long nanos)
            throws InterruptedException;
}