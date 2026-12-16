package com.marketpulse.sentinel.metrics;

import java.util.concurrent.atomic.AtomicLong;

public class MarketMetrics {

    private final AtomicLong received = new AtomicLong();
    private final AtomicLong published = new AtomicLong();
    private final AtomicLong processed = new AtomicLong();
    private final AtomicLong rejected = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();

    public void recordReceived() {
        received.incrementAndGet();
    }

    public void recordPublished() {
        published.incrementAndGet();
    }

    public void recordProcessed() {
        processed.incrementAndGet();
    }

    public void recordRejected() {
        rejected.incrementAndGet();
    }

    public void recordFailed() {
        failed.incrementAndGet();
    }

    public long getReceived() {
        return received.get();
    }

    public long getPublished() {
        return published.get();
    }

    public long getProcessed() {
        return processed.get();
    }

    public long getRejected() {
        return rejected.get();
    }

    public long getFailed() {
        return failed.get();
    }
}