package com.marketpulse.sentinel.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import static org.assertj.core.api.Assertions.assertThat;
import com.marketpulse.sentinel.persistence.*;
import com.marketpulse.sentinel.replay.ReplayService;
import com.marketpulse.sentinel.fixture.FixtureExporter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import static org.mockito.Mockito.*;

class LazyDatabaseInitializationTest {
    @Test void realDatabaseBeanRemainsUninitialized() {
        new ApplicationContextRunner().withUserConfiguration(DatabaseConfiguration.class,
            RepositoryConfiguration.class, ReplayConfiguration.class, FixtureConfiguration.class)
            .run(c -> {
                assertThat(c).hasNotFailed();
                var factory = c.getSourceApplicationContext().getBeanFactory();
                for (String name : new String[]{"databaseConnection", "tradeRepository",
                    "incidentRepository", "replayService", "fixtureExporter"}) {
                    assertThat(factory.containsBeanDefinition(name)).isTrue();
                    assertThat(factory.containsSingleton(name)).isFalse();
                }
            });
    }
    @Configuration(proxyBeanMethods = false)
    static class FakeDatabase {
        @Bean(destroyMethod = "close") @Lazy
        DatabaseConnection databaseConnection() { return mock(DatabaseConnection.class); }
    }
    @Test void repositoriesResolveOnePoolAndSpringClosesIt() {
        DatabaseConnection[] pool = new DatabaseConnection[1];
        new ApplicationContextRunner().withUserConfiguration(FakeDatabase.class,
            RepositoryConfiguration.class, ReplayConfiguration.class, FixtureConfiguration.class)
            .run(c -> {
                assertThat(c).hasNotFailed();
                var factory = c.getSourceApplicationContext().getBeanFactory();
                var provider = c.getBeanProvider(TradeRepository.class);
                assertThat(factory.containsSingleton("databaseConnection")).isFalse();
                assertThat(provider.getObject()).isSameAs(provider.getObject());
                pool[0] = c.getBean(DatabaseConnection.class);
                assertThat(c.getBean(IncidentRepository.class)).isSameAs(c.getBean(IncidentRepository.class));
                assertThat(c.getBean(ReplayService.class)).isNotNull();
                assertThat(c.getBean(FixtureExporter.class)).isNotNull();
                assertThat(c.getBean(DatabaseConnection.class)).isSameAs(pool[0]);
                verify(pool[0], never()).close();
            });
        verify(pool[0], times(1)).close();
    }
}
