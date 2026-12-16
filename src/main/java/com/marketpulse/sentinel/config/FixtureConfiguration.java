package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.fixture.FixtureSerializer;
import com.marketpulse.sentinel.fixture.FixtureExporter;
import com.marketpulse.sentinel.fixture.FixtureRunner;

import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.replay.HistoricalReplayEngine;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration(proxyBeanMethods = false)
public class FixtureConfiguration {

    @Bean
    public FixtureSerializer fixtureSerializer() {

        return new FixtureSerializer();
    }

    @Bean
    @Lazy
    public FixtureExporter fixtureExporter(
            IncidentRepository incidentRepository,
            HistoricalReplayEngine historicalReplayEngine,
            FixtureSerializer fixtureSerializer
    ) {

        return new FixtureExporter(
                incidentRepository,
                historicalReplayEngine,
                fixtureSerializer
        );
    }

    @Bean
    public FixtureRunner fixtureRunner(
            HistoricalReplayEngine historicalReplayEngine,
            FixtureSerializer fixtureSerializer
    ) {

        return new FixtureRunner(
                historicalReplayEngine,
                fixtureSerializer
        );
    }
}