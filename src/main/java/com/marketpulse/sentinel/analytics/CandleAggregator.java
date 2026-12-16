package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.Candle;
import com.marketpulse.sentinel.model.MarketEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public class CandleAggregator {

    private String symbol;
    private Instant windowStart;

    private BigDecimal open;
    private BigDecimal high;
    private BigDecimal low;
    private BigDecimal close;
    private BigDecimal volume;

    private long tradeCount;

    public Optional<Candle> update(MarketEvent event) {

        Instant bucket = event.eventTime()
            .truncatedTo(ChronoUnit.MINUTES);

        if (windowStart == null) {
            initialize(event, bucket);
            return Optional.empty();
        }

        if (bucket.isBefore(windowStart)) {
            // Late trade belonging to an older window.
            return Optional.empty();
        }

        if (bucket.isAfter(windowStart)) {

            Candle completed = snapshot();

            initialize(event, bucket);

            return Optional.of(completed);
        }

        high = high.max(event.price());
        low = low.min(event.price());
        close = event.price();

        volume = volume.add(event.quantity());
        tradeCount++;

        return Optional.empty();
    }

    private void initialize(
            MarketEvent event,
            Instant bucket) {

        symbol = event.symbol();
        windowStart = bucket;

        open = event.price();
        high = event.price();
        low = event.price();
        close = event.price();

        volume = event.quantity();
        tradeCount = 1;
    }

    private Candle snapshot() {

        return new Candle(
            symbol,
            windowStart,
            open,
            high,
            low,
            close,
            volume,
            tradeCount
        );
    }
}