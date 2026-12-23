package com.quotecalc.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens JDBC connections configured by DB_URL, DB_USER and DB_PASSWORD. */
public final class Database {
    private Database() {}

    public static Connection open() throws SQLException {
        try {
            // Explicit load: servlet containers do not auto-register drivers from WEB-INF/lib.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver missing", e);
        }
        return DriverManager.getConnection(
                env("DB_URL", "jdbc:mysql://localhost:3306/quotes"),
                env("DB_USER", "root"),
                env("DB_PASSWORD", ""));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }
}
