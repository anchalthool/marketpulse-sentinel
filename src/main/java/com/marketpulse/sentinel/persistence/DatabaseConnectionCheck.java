package com.marketpulse.sentinel.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DatabaseConnectionCheck {

    public static void main(String[] args) throws SQLException {

        String sql = """
                SELECT current_database(),
                       current_user,
                       pg_backend_pid()
                """;

        try (DatabaseConnection database =
                     new DatabaseConnection()) {

            for (int i = 0; i < 5; i++) {

                try (
                    Connection connection =
                        database.getConnection();

                    PreparedStatement statement =
                        connection.prepareStatement(sql);

                    ResultSet result =
                        statement.executeQuery()
                ) {

                    if (result.next()) {

                        System.out.println(
                            "Request: " + (i + 1)
                            + " | Database: " + result.getString(1)
                            + " | User: " + result.getString(2)
                            + " | Backend PID: " + result.getInt(3)
                        );
                    }
                }
            }
        }
    }
}