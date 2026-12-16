package com.marketpulse.sentinel.metrics;

import com.marketpulse.sentinel.processing.PartitionedEventQueue;
import com.marketpulse.sentinel.processing.MarketEventQueue;

public class MetricsReporter implements Runnable {

    private final MarketMetrics metrics;
    private final PartitionedEventQueue queue;

    private long previousProcessed;
    private long previousTime;

    public MetricsReporter(
            MarketMetrics metrics,
            PartitionedEventQueue queue) {

        this.metrics = metrics;
        this.queue = queue;
        this.previousProcessed = metrics.getProcessed();
        this.previousTime = System.nanoTime();
    }

    @Override
    public void run() {

        long currentTime = System.nanoTime();
        long currentProcessed = metrics.getProcessed();

        double elapsedSeconds =
            (currentTime - previousTime) / 1_000_000_000.0;

        double throughput =
            (currentProcessed - previousProcessed)
            / elapsedSeconds;

        long received = metrics.getReceived();
        long rejected = metrics.getRejected();

        double rejectionRate = received == 0
            ? 0.0
            : rejected * 100.0 / received;

        System.out.println("\n--- MARKET METRICS ---");

        System.out.println("Received: " + received);
        System.out.println("Published: " + metrics.getPublished());
        System.out.println("Processed: " + currentProcessed);
        System.out.println("Rejected: " + rejected);
        System.out.println("Failed: " + metrics.getFailed());

        System.out.printf(
            "Throughput: %.2f events/sec%n", throughput
        );

        System.out.printf(
            "Rejection rate: %.2f%%%n", rejectionRate
        );

        for (int i = 0; i < queue.partitionCount(); i++) {

            MarketEventQueue partition = queue.getPartition(i);

            int size = partition.size();
            int capacity = size + partition.remainingCapacity();

            double utilization = size * 100.0 / capacity;

            System.out.printf(
                "Partition %d: %d events | %.2f%% utilized%n",
                i, size, utilization
            );
        }

        previousProcessed = currentProcessed;
        previousTime = currentTime;
    }
}