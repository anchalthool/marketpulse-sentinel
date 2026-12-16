package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;
import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfiguration {

    @Bean
    public MarketMetrics marketMetrics() {

        return new MarketMetrics();
    }

    @Bean
    public PersistenceMetrics persistenceMetrics() {

        return new PersistenceMetrics();
    }

    @Bean
    public AnomalyMetrics anomalyMetrics() {

        return new AnomalyMetrics();
    }

    @Bean
    public IncidentPersistenceMetrics incidentPersistenceMetrics() {

        return new IncidentPersistenceMetrics();
    }
}