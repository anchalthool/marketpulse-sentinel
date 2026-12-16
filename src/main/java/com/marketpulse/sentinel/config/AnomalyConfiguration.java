package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.anomaly.FeedHealthMonitor;
import com.marketpulse.sentinel.anomaly.StaleFeedDetector;
import com.marketpulse.sentinel.anomaly.AnomalyEngineFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AnomalyConfiguration {

    @Bean
    public FeedHealthMonitor feedHealthMonitor(
            MarketPulseProperties properties) {

        return new FeedHealthMonitor(
                properties.anomaly().warningThreshold(),
                properties.anomaly().recoveryThreshold());
    }

    @Bean
    public StaleFeedDetector staleFeedDetector(
            MarketPulseProperties properties) {

        StaleFeedDetector detector = new StaleFeedDetector(
                properties.anomaly().staleThreshold());

        detector.registerSymbols(
                properties.symbols());

        return detector;
    }
    @Bean
public AnomalyEngineFactory anomalyEngineFactory(
        FeedHealthMonitor healthMonitor
) {

    return new AnomalyEngineFactory(
            healthMonitor
    );
}
}