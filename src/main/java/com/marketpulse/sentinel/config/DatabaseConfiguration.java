package com.marketpulse.sentinel.config;

import com.marketpulse.sentinel.persistence.DatabaseConnection;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration(proxyBeanMethods = false)
public class DatabaseConfiguration {

    @Bean(destroyMethod = "close")
    @Lazy
    public DatabaseConnection databaseConnection() {

        return new DatabaseConnection();
    }
}