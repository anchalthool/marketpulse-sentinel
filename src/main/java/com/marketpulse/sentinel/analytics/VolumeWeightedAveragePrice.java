package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.MarketEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class VolumeWeightedAveragePrice {

    private BigDecimal totalNotional = BigDecimal.ZERO;
    private BigDecimal totalVolume = BigDecimal.ZERO;

    public void update(MarketEvent event) {

        totalNotional = totalNotional.add(
            event.notionalValue()
        );

        totalVolume = totalVolume.add(
            event.quantity()
        );
    }

    public BigDecimal getVwap() {

        if (totalVolume.signum() == 0) {
            return null;
        }

        return totalNotional.divide(
            totalVolume,
            6,
            RoundingMode.HALF_UP
        );
    }

    public BigDecimal getTotalVolume() {
        return totalVolume;
    }

    public BigDecimal getTotalNotional() {
        return totalNotional;
    }

    public void reset() {
        totalNotional = BigDecimal.ZERO;
        totalVolume = BigDecimal.ZERO;
    }
}