package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.persistence.DatabaseConnection;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.boot.test.context.TestConfiguration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.net.URI;

@TestConfiguration(proxyBeanMethods = false)
public class IntegrationTestConfiguration {

    @Bean(destroyMethod = "close")
    @Primary
    public DatabaseConnection testDatabaseConnection(

            @Value("${marketpulse.test.database.url}")
            String url,

            @Value("${marketpulse.test.database.username}")
            String username,

            @Value("${marketpulse.test.database.password}")
            String password

    ) {

        validateDatabaseUrl(url);

        return new DatabaseConnection(
                url,
                username,
                password
        );
    }

    private void validateDatabaseUrl(String url) {

        if (url == null ||
                !url.startsWith("jdbc:postgresql://")) {

            throw new IllegalStateException(
                    "Invalid integration test database URL"
            );
        }

        URI uri = URI.create(
                url.substring("jdbc:".length())
        );

        if (!"/marketpulse_test".equals(uri.getPath())) {

            throw new IllegalStateException(
                    "Integration tests must use marketpulse_test"
            );
        }

        if (uri.getQuery() != null) {

            throw new IllegalStateException(
                    "Unexpected test database URL parameters"
            );
        }
    }
}