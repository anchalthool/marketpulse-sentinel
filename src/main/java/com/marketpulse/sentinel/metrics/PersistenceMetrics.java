package com.marketpulse.sentinel.metrics;

import java.util.concurrent.atomic.AtomicLong;

public class PersistenceMetrics {

    private final AtomicLong inserted = new AtomicLong();
    private final AtomicLong duplicates = new AtomicLong();
    private final AtomicLong unknown = new AtomicLong();
    private final AtomicLong rejected = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private final AtomicLong batches = new AtomicLong();

    public void recordInserted(long count) {
        inserted.addAndGet(count);
    }

    public void recordDuplicate() {
        duplicates.incrementAndGet();
    }

    public void recordUnknown() {
        unknown.incrementAndGet();
    }

    public void recordRejected() {
        rejected.incrementAndGet();
    }

    public void recordFailed(long count) {
        failed.addAndGet(count);
    }

    public void recordBatch() {
        batches.incrementAndGet();
    }

    public long getInserted() {
        return inserted.get();
    }

    public long getDuplicates() {
        return duplicates.get();
    }

    public long getUnknown() {
        return unknown.get();
    }

    public long getRejected() {
        return rejected.get();
    }

    public long getFailed() {
        return failed.get();
    }

    public long getBatches() {
        return batches.get();
    }
}