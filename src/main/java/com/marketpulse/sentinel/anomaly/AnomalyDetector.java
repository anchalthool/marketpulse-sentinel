package com.marketpulse.sentinel.anomaly;

import com.marketpulse.sentinel.model.MarketEvent;
import java.util.Optional;

public interface AnomalyDetector {

    Optional<MarketAnomaly> detect(MarketEvent event);
}