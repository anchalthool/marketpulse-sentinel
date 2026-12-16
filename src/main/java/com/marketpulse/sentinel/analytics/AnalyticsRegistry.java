package com.marketpulse.sentinel.analytics;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class AnalyticsRegistry {

    private final ConcurrentMap<String, AnalyticsSnapshot> snapshots =
            new ConcurrentHashMap<>();

    public void publish(AnalyticsSnapshot snapshot) {

        Objects.requireNonNull(
                snapshot,
                "Snapshot cannot be null"
        );

        snapshots.put(
                snapshot.symbol(),
                snapshot
        );
    }

    public Optional<AnalyticsSnapshot> getSnapshot(
            String symbol) {

        Objects.requireNonNull(
                symbol,
                "Symbol cannot be null"
        );

        return Optional.ofNullable(
                snapshots.get(symbol)
        );
    }

    public List<AnalyticsSnapshot> getAllSnapshots() {

        return snapshots.values()
                .stream()
                .sorted(
                        Comparator.comparing(
                                AnalyticsSnapshot::symbol
                        )
                )
                .toList();
    }

    public Set<String> getSymbols() {

        return Set.copyOf(
                snapshots.keySet()
        );
    }

    public boolean containsSymbol(String symbol) {

        return snapshots.containsKey(symbol);
    }

    public int size() {

        return snapshots.size();
    }

    public boolean isEmpty() {

        return snapshots.isEmpty();
    }

    public void clear() {

        snapshots.clear();
    }
}