package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.Duration;

import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Objects;
import java.util.function.LongSupplier;

public class DuplicateTradeDetector implements AnomalyDetector {

    private final int maxCapacity;
    private final long ttlNanos;
    private final LongSupplier nanoClock;

    private final LinkedHashMap<TradeKey, Long> cache =
            new LinkedHashMap<>();

    private static final ZoneId MARKET_ZONE =
            ZoneId.of("America/New_York");

    private record TradeKey(
            String exchange,
            String symbol,
            String tradeId,
            LocalDate tradeDate) {
    }

    public DuplicateTradeDetector(
            int maxCapacity,
            Duration ttl) {

        this(maxCapacity, ttl, System::nanoTime);
    }

    public DuplicateTradeDetector(
            int maxCapacity,
            Duration ttl,
            LongSupplier nanoClock) {

        Objects.requireNonNull(ttl);

        if (ttl.isNegative() || ttl.isZero()) {

            throw new IllegalArgumentException(
                    "TTL must be positive"
            );
        }

        if (maxCapacity <= 0) {

            throw new IllegalArgumentException(
                    "Capacity must be positive"
            );
        }

        this.ttlNanos = ttl.toNanos();

        this.maxCapacity = maxCapacity;

        this.nanoClock =
                Objects.requireNonNull(nanoClock);
    }

    @Override
    public Optional<MarketAnomaly> detect(
            MarketEvent event) {

        long now = nanoClock.getAsLong();

        removeExpiredEntries(now);

        TradeKey key = new TradeKey(
                event.exchange(),
                event.symbol(),
                event.tradeId(),
                event.eventTime()
                        .atZone(MARKET_ZONE)
                        .toLocalDate()
        );

        if (cache.containsKey(key)) {

            return Optional.of(new MarketAnomaly(
                    UUID.randomUUID(),
                    AnomalyType.DUPLICATE_TRADE,
                    AnomalySeverity.WARNING,
                    event.symbol(),
                    Instant.now(),
                    "Duplicate market trade detected",
                    Map.of(
                            "tradeId", event.tradeId(),
                            "exchange", event.exchange(),
                            "tradeDate",
                            key.tradeDate().toString()
                    )
            ));
        }

        if (cache.size() >= maxCapacity) {

            cache.pollFirstEntry();
        }

        cache.put(key, now);

        return Optional.empty();
    }

    private void removeExpiredEntries(long now) {

        Iterator<Map.Entry<TradeKey, Long>> iterator =
                cache.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<TradeKey, Long> entry =
                    iterator.next();

            if (now - entry.getValue() >= ttlNanos) {

                iterator.remove();

            } else {

                break;
            }
        }
    }

    public int size() {

        return cache.size();
    }
}