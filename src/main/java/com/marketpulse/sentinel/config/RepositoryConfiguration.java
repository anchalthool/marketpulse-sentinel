package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.persistence.DatabaseConnection;
import com.marketpulse.sentinel.persistence.TradeRepository;
import com.marketpulse.sentinel.persistence.PostgresTradeRepository;
import com.marketpulse.sentinel.persistence.IncidentRepository;
import com.marketpulse.sentinel.persistence.PostgresIncidentRepository;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration(proxyBeanMethods = false)
public class RepositoryConfiguration {

    @Bean
    @Lazy
    public TradeRepository tradeRepository(
            DatabaseConnection database) {

        return new PostgresTradeRepository(database);
    }

    @Bean
    @Lazy
    public IncidentRepository incidentRepository(
            DatabaseConnection database) {

        return new PostgresIncidentRepository(database);
    }
}