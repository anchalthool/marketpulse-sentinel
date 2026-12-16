package com.marketpulse.sentinel.integration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseSafetyGuard {

    private static final String EXPECTED_DATABASE =
            "marketpulse_test";

    private DatabaseSafetyGuard() {
    }

    public static void requireTestDatabase(
            Connection connection
    ) throws SQLException {

        try (
                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(
                                "SELECT current_database()"
                        )
        ) {

            if (!result.next()) {

                throw new IllegalStateException(
                        "Unable to identify current database"
                );
            }

            String databaseName = result.getString(1);

            if (!EXPECTED_DATABASE.equals(databaseName)) {

                throw new IllegalStateException(
                        "Unsafe database operation blocked. "
                                + "Expected marketpulse_test"
                );
            }
        }
    }
}