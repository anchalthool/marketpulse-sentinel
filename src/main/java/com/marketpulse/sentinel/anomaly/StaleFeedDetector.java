package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.time.Clock;
import java.util.function.LongSupplier;
import java.util.Objects;

public class StaleFeedDetector {

    private final long staleThresholdNanos;

    private final MarketSession marketSession =
        new MarketSession();

    private final Map<String, FeedState> feeds =
        new ConcurrentHashMap<>();

    private record FeedState(
        long lastReceivedNanos,
        boolean alerted
    ) {}
    private final Clock wallClock;

private final LongSupplier nanoClock;

    public StaleFeedDetector(Duration threshold) {

    this(
        threshold,
        Clock.systemUTC(),
        System::nanoTime
    );
}

public StaleFeedDetector(
        Duration threshold,
        Clock wallClock,
        LongSupplier nanoClock) {

    if (threshold.isZero()
            || threshold.isNegative()) {

        throw new IllegalArgumentException(
            "Threshold must be positive"
        );
    }

    this.staleThresholdNanos =
        threshold.toNanos();

    this.wallClock =
        Objects.requireNonNull(wallClock);

    this.nanoClock =
        Objects.requireNonNull(nanoClock);
}

    public void registerSymbols(Set<String> symbols) {

        long now = nanoClock.getAsLong();

        for (String symbol : symbols) {

            feeds.putIfAbsent(
                symbol,
                new FeedState(now, false)
            );
        }
    }

    public void recordEvent(MarketEvent event) {

        feeds.compute(event.symbol(), (symbol, state) ->
            new FeedState(nanoClock.getAsLong(), false)
        );
    }
    

    public List<MarketAnomaly> check() {

        List<MarketAnomaly> anomalies =
            new ArrayList<>();

        Instant now = wallClock.instant();

        boolean marketOpen =
            marketSession.isRegularSession(now);

        for (String symbol : feeds.keySet()) {

            feeds.computeIfPresent(symbol, (key, state) -> {

                long currentNanos = nanoClock.getAsLong();

                if (!marketOpen) {

                    return new FeedState(
                        currentNanos, false
                    );
                }

                long elapsed =
                    currentNanos - state.lastReceivedNanos();

                if (elapsed >= staleThresholdNanos
                        && !state.alerted()) {

                    anomalies.add(new MarketAnomaly(
                        UUID.randomUUID(),
                        AnomalyType.STALE_FEED,
                        AnomalySeverity.WARNING,
                        symbol,
                        now,
                        "No recent market trades received",
                        Map.of(
                            "elapsedMillis",
                            String.valueOf(elapsed / 1_000_000),

                            "thresholdMillis",
                            String.valueOf(
                                staleThresholdNanos / 1_000_000
                            )
                        )
                    ));

                    return new FeedState(
                        state.lastReceivedNanos(),
                        true
                    );
                }

                return state;
            });
        }

        return anomalies;
    }
}