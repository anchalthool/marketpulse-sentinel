package com.marketpulse.sentinel.analytics;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsRegistryConcurrencyTest {

    private AnalyticsSnapshot snapshot(
            String symbol,
            long count
    ) {

        Instant now = Instant.now();

        BigDecimal price = BigDecimal.valueOf(count);

        return new AnalyticsSnapshot(
                symbol,
                price,
                count,
                null,
                null,
                null,
                price,
                BigDecimal.TEN.multiply(
                        BigDecimal.valueOf(count)
                ),
                null,
                price,
                price,
                BigDecimal.ZERO,
                now,
                now
        );
    }

    @Test
    void shouldSupportConcurrentWritersAndReaders()
            throws Exception {

        AnalyticsRegistry registry =
                new AnalyticsRegistry();

        List<String> symbols =
                List.of("AAPL", "NVDA", "MSFT");

        int updates = 10_000;
        int readerCount = 5;

        ExecutorService executor =
                Executors.newFixedThreadPool(8);

        CountDownLatch startSignal =
                new CountDownLatch(1);

        List<Future<?>> futures =
                new ArrayList<>();

        try {

            // Three processing workers

            for (String symbol : symbols) {

                futures.add(executor.submit(() -> {

                    startSignal.await();

                    for (int i = 1; i <= updates; i++) {

                        registry.publish(
                                snapshot(symbol, i)
                        );
                    }

                    return null;
                }));
            }

            // Five concurrent HTTP readers

            for (int reader = 0;
                 reader < readerCount;
                 reader++) {

                futures.add(executor.submit(() -> {

                    startSignal.await();

                    for (int i = 0; i < updates; i++) {

                        for (AnalyticsSnapshot snapshot :
                                registry.getAllSnapshots()) {

                            assertEquals(
                                    BigDecimal.valueOf(
                                            snapshot.tradeCount()
                                    ),
                                    snapshot.lastPrice()
                            );

                            assertEquals(
                                    BigDecimal.TEN.multiply(
                                            BigDecimal.valueOf(
                                                    snapshot.tradeCount()
                                            )
                                    ),
                                    snapshot.totalVolume()
                            );
                        }
                    }

                    return null;
                }));
            }

            // Release all tasks

            startSignal.countDown();

            // Wait for every task and propagate failures

            for (Future<?> future : futures) {

                future.get(30, TimeUnit.SECONDS);
            }

            assertEquals(3, registry.size());

            for (String symbol : symbols) {

                AnalyticsSnapshot latest =
                        registry.getSnapshot(symbol)
                                .orElseThrow();

                assertEquals(
                        updates,
                        latest.tradeCount()
                );
            }

        } finally {

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            5,
                            TimeUnit.SECONDS
                    )
            );
        }
    }
}