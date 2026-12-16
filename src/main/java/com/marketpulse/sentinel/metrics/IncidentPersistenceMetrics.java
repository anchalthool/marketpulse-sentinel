package com.marketpulse.sentinel.metrics;

import java.util.concurrent.atomic.AtomicLong;

public class IncidentPersistenceMetrics {

    private final AtomicLong queued = new AtomicLong();

    private final AtomicLong saved = new AtomicLong();

    private final AtomicLong duplicates = new AtomicLong();

    private final AtomicLong rejected = new AtomicLong();

    private final AtomicLong failed = new AtomicLong();

    private final AtomicLong retries = new AtomicLong();

    public void recordQueued() {
        queued.incrementAndGet();
    }

    public void recordSaved() {
        saved.incrementAndGet();
    }

    public void recordDuplicate() {
        duplicates.incrementAndGet();
    }

    public void recordRejected() {
        rejected.incrementAndGet();
    }

    public void recordFailed() {
        failed.incrementAndGet();
    }

    public void recordRetry() {
        retries.incrementAndGet();
    }

    public long getQueued() {
        return queued.get();
    }

    public long getSaved() {
        return saved.get();
    }

    public long getDuplicates() {
        return duplicates.get();
    }

    public long getRejected() {
        return rejected.get();
    }

    public long getFailed() {
        return failed.get();
    }

    public long getRetries() {
        return retries.get();
    }
}