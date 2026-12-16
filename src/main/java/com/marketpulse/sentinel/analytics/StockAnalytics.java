package com.marketpulse.sentinel.analytics;

import com.marketpulse.sentinel.model.MarketEvent;
import com.marketpulse.sentinel.model.Candle;
import java.math.BigDecimal;
import java.util.Optional;
import java.time.Instant;

public class StockAnalytics {

    private final MovingAverage sma20 = new MovingAverage(20);
    private final MovingAverage sma50 = new MovingAverage(50);
    private final MovingAverage sma200 = new MovingAverage(200);

    private final VolumeWeightedAveragePrice vwap = new VolumeWeightedAveragePrice();

    private final CandleAggregator candleAggregator = new CandleAggregator();

    private final RollingVolatility volatility = new RollingVolatility(100);

    // NEW: Rolling price range
    private final RollingPriceRange priceRange = new RollingPriceRange(100);

    private BigDecimal lastPrice;
    private long tradeCount;

    public Optional<Candle> update(MarketEvent event) {

        BigDecimal price = event.price();

        sma20.add(price);
        sma50.add(price);
        sma200.add(price);

        vwap.update(event);
        volatility.update(price);

        // NEW: Update rolling high and low
        priceRange.update(price);

        lastPrice = price;
        tradeCount++;

        return candleAggregator.update(event);
    }

    public AnalyticsSnapshot createSnapshot(MarketEvent event) {

    return new AnalyticsSnapshot(
            event.symbol(),
            getLastPrice(),
            getTradeCount(),
            getSma20(),
            getSma50(),
            getSma200(),
            getVwap(),
            getTotalVolume(),
            getVolatility(),
            getRollingHigh(),
            getRollingLow(),
            getPriceRange(),
            event.eventTime(),
            Instant.now()
    );
}

    public BigDecimal getLastPrice() {
        return lastPrice;
    }

    public long getTradeCount() {
        return tradeCount;
    }

    public BigDecimal getSma20() {
        return sma20.isReady()
                ? sma20.getAverage()
                : null;
    }

    public BigDecimal getSma50() {
        return sma50.isReady()
                ? sma50.getAverage()
                : null;
    }

    public BigDecimal getSma200() {
        return sma200.isReady()
                ? sma200.getAverage()
                : null;
    }

    public BigDecimal getVwap() {
        return vwap.getVwap();
    }

    public BigDecimal getTotalVolume() {
        return vwap.getTotalVolume();
    }

    public BigDecimal getTotalNotional() {
        return vwap.getTotalNotional();
    }

    public Double getVolatility() {
        return volatility.getVolatility();
    }

    // NEW: Rolling price range getters

    public BigDecimal getRollingHigh() {
        return priceRange.getMax();
    }

    public BigDecimal getRollingLow() {
        return priceRange.getMin();
    }

    public BigDecimal getPriceRange() {
        return priceRange.getRange();
    }
}