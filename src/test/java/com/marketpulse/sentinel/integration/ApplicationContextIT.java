package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.api.controller.*;
import com.marketpulse.sentinel.api.exception.GlobalExceptionHandler;

import com.marketpulse.sentinel.metrics.MarketMetrics;
import com.marketpulse.sentinel.metrics.PersistenceMetrics;
import com.marketpulse.sentinel.metrics.AnomalyMetrics;
import com.marketpulse.sentinel.metrics.IncidentPersistenceMetrics;

import com.marketpulse.sentinel.persistence.TradeRepository;
import com.marketpulse.sentinel.persistence.IncidentRepository;

import com.marketpulse.sentinel.replay.HistoricalReplayEngine;
import com.marketpulse.sentinel.replay.AnomalyComparator;

import com.marketpulse.sentinel.service.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.*;

class ApplicationContextIT extends BaseIntegrationTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private Environment environment;

    // =========================================
    // Application context
    // =========================================

    @Test
    void shouldLoadApplicationContext() {

        assertNotNull(context);
    }

    @Test
    void shouldActivateTestProfile() {

        assertTrue(
                environment.matchesProfiles("test")
        );
    }

    @Test
    void shouldDisableLiveMarketRuntime() {

        assertEquals(
                "false",
                environment.getProperty(
                        "marketpulse.runtime.enabled"
                )
        );

        assertFalse(
                context.containsBean("marketDataLifecycle")
        );
    }

    // =========================================
    // Configuration binding
    // =========================================

    @Test
    void shouldLoadTestProcessingConfiguration() {

        assertEquals(
                3,
                environment.getProperty(
                        "marketpulse.processing.partition-count",
                        Integer.class
                )
        );

        assertEquals(
                1000,
                environment.getProperty(
                        "marketpulse.processing.queue-capacity",
                        Integer.class
                )
        );
    }

    @Test
    void shouldLoadTestPersistenceConfiguration() {

        assertEquals(
                2000,
                environment.getProperty(
                        "marketpulse.persistence.queue-capacity",
                        Integer.class
                )
        );

        assertEquals(
                100,
                environment.getProperty(
                        "marketpulse.persistence.batch-size",
                        Integer.class
                )
        );
    }

    // =========================================
    // Controller registration
    // =========================================

    @ParameterizedTest
    @ValueSource(classes = {
            SymbolController.class,
            TradeController.class,
            AnalyticsController.class,
            HealthController.class,
            MetricsController.class,
            AnomalyController.class,
            IncidentController.class,
            ReplayController.class
    })
    void shouldRegisterController(Class<?> controllerType) {

        assertNotNull(
                context.getBean(controllerType)
        );
    }

    // =========================================
    // Service registration
    // =========================================

    @ParameterizedTest
    @ValueSource(classes = {
            SymbolService.class,
            TradeService.class,
            AnalyticsService.class,
            HealthService.class,
            MetricsService.class,
            AnomalyService.class,
            IncidentService.class,
            ReplayApplicationService.class
    })
    void shouldRegisterService(Class<?> serviceType) {

        assertNotNull(
                context.getBean(serviceType)
        );
    }

    // =========================================
    // Metrics registration
    // =========================================

    @ParameterizedTest
    @ValueSource(classes = {
            MarketMetrics.class,
            PersistenceMetrics.class,
            AnomalyMetrics.class,
            IncidentPersistenceMetrics.class
    })
    void shouldRegisterMetrics(Class<?> metricsType) {

        assertNotNull(
                context.getBean(metricsType)
        );
    }

    @Test
    void shouldShareSingletonMetricsInstance() {

        MarketMetrics first =
                context.getBean(MarketMetrics.class);

        MarketMetrics second =
                context.getBean(MarketMetrics.class);

        assertSame(first, second);
    }

    // =========================================
    // Repository registration
    // =========================================

    @Test
    void shouldRegisterTradeRepository() {

        assertNotNull(
                context.getBean(TradeRepository.class)
        );
    }

    @Test
    void shouldRegisterIncidentRepository() {

        assertNotNull(
                context.getBean(IncidentRepository.class)
        );
    }

    // =========================================
    // Replay components
    // =========================================

    @Test
    void shouldRegisterHistoricalReplayEngine() {

        assertNotNull(
                context.getBean(
                        HistoricalReplayEngine.class
                )
        );
    }

    @Test
    void shouldRegisterAnomalyComparator() {

        assertNotNull(
                context.getBean(AnomalyComparator.class)
        );
    }

    @Test
    void shouldRegisterReplayExecutionGuard() {

        assertNotNull(
                context.getBean(
                        ReplayExecutionGuard.class
                )
        );
    }

    @Test
    void shouldRegisterReplayRequestValidator() {

        assertNotNull(
                context.getBean(
                        ReplayRequestValidator.class
                )
        );
    }

    // =========================================
    // Exception handler
    // =========================================

    @Test
    void shouldDiscoverGlobalExceptionHandler() {

        assertNotNull(
                context.getBean(
                        GlobalExceptionHandler.class
                )
        );
    }

    // =========================================
    // Database connectivity and isolation
    // =========================================

    @Test
    void shouldConnectToTestDatabase() throws Exception {

        try (
                Connection connection =
                        databaseConnection.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(
                                "SELECT current_database()"
                        )
        ) {

            assertTrue(result.next());

            assertEquals(
                    "marketpulse_test",
                    result.getString(1)
            );
        }
    }

    @Test
    void shouldUsePrimaryTestDatabaseConnection() {

        assertSame(
                context.getBean("testDatabaseConnection"),
                databaseConnection
        );
    }

    @Test
    void shouldHaveRequiredDatabaseTables()
            throws Exception {

        String sql = """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN (
                      'market_trades',
                      'market_incidents',
                      'incident_events'
                  )
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(sql)
        ) {

            assertTrue(result.next());

            assertEquals(3, result.getInt(1));
        }
    }

    // =========================================
    // Actuator
    // =========================================

    @Test
    void shouldExposeApplicationHealth()
            throws Exception {

        mockMvc.perform(
                get("/actuator/health")
        )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.status").value("UP")
                );
    }

    // =========================================
    // REST request pipeline
    // =========================================

    @Test
    void shouldServeConfiguredSymbols()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/symbols")
        )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success").value(true)
                )
                .andExpect(
                        jsonPath("$.data.length()").value(5)
                );
    }
}