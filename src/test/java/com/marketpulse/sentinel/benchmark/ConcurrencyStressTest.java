package com.marketpulse.sentinel.benchmark;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.processing.PartitionedEventQueue;
import com.marketpulse.sentinel.analytics.AnalyticsEngine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyStressTest {

    private static final String[] SYMBOLS = {
        "AAPL", "MSFT", "NVDA", "AMZN",
        "GOOGL", "META", "TSLA", "JPM",
        "GS", "AMD"
    };

    @Test
    void benchmarkPipeline() throws Exception {

        int partitions = Integer.getInteger(
                "benchmark.partitions", 3);

        int rate = Integer.getInteger(
                "benchmark.rate", 1000);

        int seconds = Integer.getInteger(
                "benchmark.seconds", 10);

        int capacity = Integer.getInteger(
                "benchmark.capacity", 10000);

        assertTrue(rate > 0 && rate <= 100000);
        assertTrue(seconds > 0 && seconds <= 60);

        int totalEvents = rate * seconds;

        PartitionedEventQueue queue =
                new PartitionedEventQueue(
                        partitions, capacity);

        LongAdder accepted = new LongAdder();
        LongAdder rejected = new LongAdder();
        LongAdder processed = new LongAdder();

        AtomicInteger latencyIndex = new AtomicInteger();

        AtomicBoolean producerFinished =
                new AtomicBoolean(false);

        long[] latencies = new long[totalEvents];

        ExecutorService executor =
                Executors.newFixedThreadPool(partitions);

        Future<?>[] workers = new Future<?>[partitions];

        long start = System.nanoTime();

        try {

            // Start one consumer per partition
            for (int i = 0; i < partitions; i++) {

                final int partition = i;

                workers[i] = executor.submit(() -> {

                    AnalyticsEngine analytics =
                            new AnalyticsEngine();

                    try {
                        while (!Thread.currentThread()
                                .isInterrupted()) {

                            MarketEvent event =
                                    queue.getPartition(partition)
                                         .consume();

                            analytics.process(event);

                            long latency = Duration.between(
                                    event.receivedTime(),
                                    Instant.now()
                            ).toNanos();

                            int index =
                                    latencyIndex.getAndIncrement();

                            latencies[index] = latency;

                            processed.increment();
                        }

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }

            // Rate-controlled producer
            long producerStart = System.nanoTime();

            long interval = 1_000_000_000L / rate;

            ThreadLocalRandom random =
                    ThreadLocalRandom.current();

            for (int i = 0; i < totalEvents; i++) {

                long deadline =
                        producerStart + i * interval;

                long remaining;

                while ((remaining =
                        deadline - System.nanoTime()) > 0) {

                    LockSupport.parkNanos(remaining);
                }

                Instant now = Instant.now();

                MarketEvent event = new MarketEvent(
                        "SYNTHETIC",
                        SYMBOLS[random.nextInt(SYMBOLS.length)],
                        "trade-" + i,
                        BigDecimal.valueOf(
                                random.nextLong(10000, 50000), 2),
                        BigDecimal.valueOf(
                                random.nextInt(1, 1000)),
                        now,
                        now
                );

                if (queue.publish(event)) {
                    accepted.increment();
                } else {
                    rejected.increment();
                }
            }

            producerFinished.set(true);

            double generationSeconds =
                    (System.nanoTime() - producerStart)
                            / 1_000_000_000.0;

            // Allow consumers to drain the queues
            long drainDeadline =
                    System.nanoTime()
                            + TimeUnit.SECONDS.toNanos(30);

            while (processed.sum() < accepted.sum()
                    && System.nanoTime() < drainDeadline) {

                Thread.sleep(10);
            }

            double elapsed =
                    (System.nanoTime() - start)
                            / 1_000_000_000.0;

            long[] samples = Arrays.copyOf(
                    latencies, latencyIndex.get());

            Arrays.sort(samples);

            System.out.println(
                    "\n========== BENCHMARK ==========");

            System.out.println("Partitions: " + partitions);
            System.out.println("Target rate: " + rate);
            System.out.println("Attempted: " + totalEvents);
            System.out.println("Accepted: " + accepted.sum());
            System.out.println("Rejected: " + rejected.sum());
            System.out.println("Processed: " + processed.sum());

            System.out.printf(
                    "Actual generation rate: %.2f events/sec%n",
                    totalEvents / generationSeconds);

            System.out.printf(
                    "Throughput: %.2f events/sec%n",
                    processed.sum() / elapsed);

            System.out.printf(
                    "Rejection rate: %.2f%%%n",
                    rejected.sum() * 100.0 / totalEvents);

            System.out.printf(
                    "P50 latency: %.3f ms%n",
                    percentile(samples, 0.50));

            System.out.printf(
                    "P95 latency: %.3f ms%n",
                    percentile(samples, 0.95));

            System.out.printf(
                    "P99 latency: %.3f ms%n",
                    percentile(samples, 0.99));

            System.out.println(
                    "===============================");

            assertEquals(
                    totalEvents,
                    accepted.sum() + rejected.sum());

            assertEquals(
                    accepted.sum(),
                    processed.sum(),
                    "Accepted events must be processed");

        } finally {

            executor.shutdownNow();

            assertTrue(executor.awaitTermination(
                    10, TimeUnit.SECONDS));
        }
    }

    private double percentile(long[] values, double p) {

        if (values.length == 0) {
            return Double.NaN;
        }

        int index = Math.max(
                0, (int) Math.ceil(p * values.length) - 1);

        return values[index] / 1_000_000.0;
    }
}