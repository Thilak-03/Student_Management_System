
package com.student;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    public static Connection getConnection()
            throws SQLException {

        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        // Check environment variables
        if (url == null || url.isBlank()) {
            throw new SQLException("DB_URL is missing in Render");
        }

        if (user == null || user.isBlank()) {
            throw new SQLException("DB_USER is missing in Render");
        }

        if (password == null || password.isBlank()) {
            throw new SQLException("DB_PASSWORD is missing in Render");
        }

        // Load MySQL JDBC driver
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "MySQL JDBC driver not found in application", e
            );
        }

        // Connect to TiDB
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new SQLException(
                "TiDB database connection failed: " + e.getMessage(), e
            );
        }
    }
}
