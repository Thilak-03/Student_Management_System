package com.student;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }

    public static Connection getConnection() throws Exception {
        String host = env("DB_HOST", "localhost");
        String port = env("DB_PORT", "4000");
        String name = env("DB_NAME", "test");
        String user = env("DB_USER", "root");
        String pass = env("DB_PASSWORD", "");

        // TiDB Cloud requires SSL. Use DB_SSL=false only for a local MySQL.
        String ssl = env("DB_SSL", "true").equals("false") ? "DISABLED" : "VERIFY_IDENTITY";

        String url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?sslMode=" + ssl + "&serverTimezone=UTC";

        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(url, user, pass);
    }
}
