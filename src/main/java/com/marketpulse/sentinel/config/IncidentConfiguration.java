package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.incident.IncidentRecorder;
import com.marketpulse.sentinel.incident.IncidentPersistenceHandler;
import com.marketpulse.sentinel.persistence.IncidentPersistenceQueue;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class IncidentConfiguration {

    @Bean
    public IncidentRecorder incidentRecorder(
            MarketPulseProperties properties
    ) {

        return new IncidentRecorder(
                properties.incident().preCapture(),
                properties.incident().postCapture(),
                properties.incident().bufferCapacity(),
                properties.incident().eventCapacity()
        );
    }

    @Bean
    public IncidentPersistenceQueue incidentPersistenceQueue(
            MarketPulseProperties properties
    ) {

        return new IncidentPersistenceQueue(
                properties.incident().persistenceQueueCapacity()
        );
    }

    @Bean
    public IncidentPersistenceHandler incidentPersistenceHandler(
            IncidentPersistenceQueue queue,
            IncidentPersistenceMetrics metrics
    ) {

        return new IncidentPersistenceHandler(
                queue,
                metrics
        );
    }
}