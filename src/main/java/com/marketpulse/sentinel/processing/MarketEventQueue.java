package com.marketpulse.sentinel.processing;

import com.marketpulse.sentinel.model.MarketEvent;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ArrayBlockingQueue;

public class MarketEventQueue {

    private final BlockingQueue<MarketEvent> queue;
    
    public MarketEventQueue(int capacity) {
        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    public boolean publish(MarketEvent event) {
        return queue.offer(event);
    }

    public MarketEvent consume() throws InterruptedException {
        return queue.take();
    }

    public int size() {
        return queue.size();
    }

    public int remainingCapacity() {
        return queue.remainingCapacity();
    }
}