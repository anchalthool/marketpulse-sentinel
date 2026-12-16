package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.incident.MarketIncident;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class IncidentPersistenceQueue {

    private final BlockingQueue<MarketIncident> queue;

    private final int capacity;

    public IncidentPersistenceQueue(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                "Capacity must be positive"
            );
        }

        this.capacity = capacity;

        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    public boolean publish(MarketIncident incident) {

        Objects.requireNonNull(incident);

        return queue.offer(incident);
    }

    public MarketIncident poll(
            long timeout,
            TimeUnit unit) throws InterruptedException {

        return queue.poll(timeout, unit);
    }

    public int size() {
        return queue.size();
    }

    public int capacity() {
        return capacity;
    }

    public int remainingCapacity() {
        return queue.remainingCapacity();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }
}