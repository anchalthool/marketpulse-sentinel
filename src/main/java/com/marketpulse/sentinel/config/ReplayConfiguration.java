package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.replay.HistoricalReplayEngine;
import com.marketpulse.sentinel.replay.AnomalyComparator;
import com.marketpulse.sentinel.replay.ReplayService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration(proxyBeanMethods = false)
public class ReplayConfiguration {

    @Bean
    public HistoricalReplayEngine historicalReplayEngine() {

        return new HistoricalReplayEngine();
    }

    @Bean
    public AnomalyComparator anomalyComparator() {

        return new AnomalyComparator();
    }

    @Bean
    @Lazy
    public ReplayService replayService(
            IncidentRepository incidentRepository,
            HistoricalReplayEngine historicalReplayEngine,
            AnomalyComparator anomalyComparator
    ) {

        return new ReplayService(
                incidentRepository,
                historicalReplayEngine,
                anomalyComparator
        );
    }
}