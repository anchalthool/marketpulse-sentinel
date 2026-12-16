package com.marketpulse.sentinel.integration;

import com.marketpulse.sentinel.MarketpulseSentinelApplication;
import com.marketpulse.sentinel.persistence.DatabaseConnection;

import org.junit.jupiter.api.BeforeEach;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Connection;
import java.sql.SQLException;

@SpringBootTest(
        classes = MarketpulseSentinelApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "marketpulse.runtime.enabled=false"
)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTestConfiguration.class)
public abstract class BaseIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected DatabaseConnection databaseConnection;

    @BeforeEach
    void verifyDatabaseSafety() throws SQLException {

        try (
                Connection connection =
                        databaseConnection.getConnection()
        ) {

            DatabaseSafetyGuard.requireTestDatabase(
                    connection
            );
        }
    }
}