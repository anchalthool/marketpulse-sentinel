package com.marketpulse.sentinel.benchmark;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.processing.PartitionedEventQueue;
import com.marketpulse.sentinel.metrics.MarketMetrics;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class SyntheticMarketEventGenerator {

    private static final String[] SYMBOLS = {
        "AAPL", "MSFT", "NVDA", "AMZN",
        "GOOGL", "META", "TSLA", "JPM",
        "GS", "AMD"
    };

    private final PartitionedEventQueue queue;
    private final MarketMetrics metrics;

    private final String runId = UUID.randomUUID().toString();
    private long tradeSequence = 0;

    public SyntheticMarketEventGenerator(
            PartitionedEventQueue queue,
            MarketMetrics metrics) {

        this.queue = queue;
        this.metrics = metrics;
    }

    public MarketEvent generateEvent() {

        ThreadLocalRandom random =
            ThreadLocalRandom.current();

        String symbol =
            SYMBOLS[random.nextInt(SYMBOLS.length)];

        BigDecimal price = BigDecimal.valueOf(
            random.nextLong(10000, 50000), 2
        );

        BigDecimal quantity = BigDecimal.valueOf(
            random.nextInt(1, 1000)
        );

        Instant now = Instant.now();

        return new MarketEvent(
            "SYNTHETIC",
            symbol,
            runId + "-" + (++tradeSequence),
            price,
            quantity,
            now,
            now
        );
    }

    public void publishEvent() {

        MarketEvent event = generateEvent();

        metrics.recordReceived();

        if (queue.publish(event)) {
            metrics.recordPublished();
        } else {
            metrics.recordRejected();
        }
    }
}