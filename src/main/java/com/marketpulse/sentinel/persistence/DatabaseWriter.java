package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;

import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class DatabaseWriter implements Runnable {

    private final PersistenceQueue queue;
    private final TradeRepository repository;
    private final PersistenceMetrics metrics;

    private final int batchSize;
    private final long flushIntervalMillis;

    private volatile boolean running = true;

    public DatabaseWriter(
            PersistenceQueue queue,
            TradeRepository repository,
            PersistenceMetrics metrics,
            int batchSize,
            long flushIntervalMillis) {

        if (batchSize <= 0 || flushIntervalMillis <= 0) {
            throw new IllegalArgumentException(
                "Batch size and flush interval must be positive"
            );
        }

        this.queue = queue;
        this.repository = repository;
        this.metrics = metrics;
        this.batchSize = batchSize;
        this.flushIntervalMillis = flushIntervalMillis;
    }

    @Override
    public void run() {

        List<MarketEvent> batch =
            new ArrayList<>(batchSize);

        try {

            while (running || !queue.isEmpty()) {

                MarketEvent first =
                    queue.poll(100, TimeUnit.MILLISECONDS);

                if (first == null) {
                    continue;
                }

                batch.add(first);

                long deadline = System.nanoTime()
                    + TimeUnit.MILLISECONDS.toNanos(
                        flushIntervalMillis
                    );

                while (batch.size() < batchSize) {

                    queue.drainTo(
                        batch,
                        batchSize - batch.size()
                    );

                    if (batch.size() >= batchSize) {
                        break;
                    }

                    if (!running && queue.isEmpty()) {
                        break;
                    }

                    long remaining =
                        deadline - System.nanoTime();

                    if (remaining <= 0) {
                        break;
                    }

                    MarketEvent next = queue.poll(
                        remaining,
                        TimeUnit.NANOSECONDS
                    );

                    if (next == null) {
                        break;
                    }

                    batch.add(next);
                }

                persistBatch(batch);

                batch.clear();
            }

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.err.println(
                "Database writer interrupted. "
                + "Unconfirmed batch size: " + batch.size()
                + " | Queued events: " + queue.size()
            );
        }
    }

    private void persistBatch(List<MarketEvent> batch)
            throws InterruptedException {

        int maxAttempts = 4;

        for (int attempt = 1;
                attempt <= maxAttempts;
                attempt++) {

            try {

                int[] results = repository.saveBatch(batch);

                for (int result : results) {

                    if (result > 0) {

                        metrics.recordInserted(result);

                    } else if (result == 0) {

                        metrics.recordDuplicate();

                    } else if (
                        result == Statement.SUCCESS_NO_INFO
                    ) {

                        metrics.recordUnknown();

                    } else {

                        metrics.recordFailed(1);
                    }
                }

                metrics.recordBatch();

                System.out.println(
                    "Database batch committed: "
                    + batch.size() + " trades"
                );

                return;

            } catch (SQLException e) {

                System.err.println(
                    "Database attempt " + attempt
                    + " failed: " + e.getMessage()
                );

                if (attempt == maxAttempts) {

                    metrics.recordFailed(batch.size());

                    System.err.println(
                        "Batch abandoned after retries: "
                        + batch.size()
                    );

                    return;
                }

                Thread.sleep(200L * (1L << (attempt - 1)));
            }
        }
    }

    public void stop() {

        running = false;
    }
}