package com.marketpulse.sentinel.persistence;

import com.marketpulse.sentinel.model.MarketEvent;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class PersistenceQueue {

    private final BlockingQueue<MarketEvent> queue;

    public PersistenceQueue(int capacity) {

        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    public boolean publish(MarketEvent event) {

        return queue.offer(event);
    }

    public MarketEvent poll(long timeout, TimeUnit unit)
            throws InterruptedException {

        return queue.poll(timeout, unit);
    }

    public int drainTo(
            List<MarketEvent> destination,
            int maxElements) {

        return queue.drainTo(destination, maxElements);
    }

    public int size() {

        return queue.size();
    }

    public boolean isEmpty() {

        return queue.isEmpty();
    }
}