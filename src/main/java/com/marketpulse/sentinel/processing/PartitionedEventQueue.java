package com.marketpulse.sentinel.processing;

import com.marketpulse.sentinel.model.MarketEvent;

public class PartitionedEventQueue {

    private final MarketEventQueue[] partitions;

    public PartitionedEventQueue(
            int partitionCount,
            int capacityPerPartition) {

        if (partitionCount <= 0) {
            throw new IllegalArgumentException(
                "Partition count must be positive"
            );
        }

        partitions = new MarketEventQueue[partitionCount];

        for (int i = 0; i < partitionCount; i++) {
            partitions[i] =
                new MarketEventQueue(capacityPerPartition);
        }
    }

    public int getPartitionIndex(String symbol) {
        return Math.floorMod(
            symbol.hashCode(),
            partitions.length
        );
    }

    public boolean publish(MarketEvent event) {
        int index = getPartitionIndex(event.symbol());

        return partitions[index].publish(event);
    }

    public MarketEventQueue getPartition(int index) {
        return partitions[index];
    }

    public int partitionCount() {
        return partitions.length;
    }
}