package com.quotecalc.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.Properties;

/**
 * Opens JDBC connections configured by DB_URL, DB_USER and DB_PASSWORD. The first
 * connection creates any missing tables and fills an empty database with sample data.
 */
public final class Database {
    private static boolean ready;

    private Database() {}

    public static Connection open() throws SQLException {
        try {
            // Explicit load: servlet containers do not auto-register drivers from WEB-INF/lib.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver missing", e);
        }
        Connection db = connect();
        try {
            prepare(db);
            return db;
        } catch (SQLException | RuntimeException e) {
            db.close();
            throw e;
        }
    }

    /** Hosted databases may sleep when idle, so keep trying for DB_WAIT_SECONDS while one wakes up. */
    private static Connection connect() throws SQLException {
        Properties login = new Properties();
        login.setProperty("user", env("DB_USER", "root"));
        login.setProperty("password", env("DB_PASSWORD", ""));
        login.setProperty("connectTimeout", "5000");
        String url = env("DB_URL", "jdbc:mysql://localhost:3306/quotes");
        long deadline = System.nanoTime() + Duration.ofSeconds(Long.parseLong(env("DB_WAIT_SECONDS", "0"))).toNanos();
        while (true) {
            try {
                return DriverManager.getConnection(url, login);
            } catch (SQLException e) {
                boolean unreachable = e.getSQLState() != null && e.getSQLState().startsWith("08");
                if (!unreachable || System.nanoTime() > deadline) throw e;
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private static synchronized void prepare(Connection db) throws SQLException {
        if (ready) return;
        run(db, "/db/schema.sql");
        boolean empty;
        try (Statement st = db.createStatement();
             ResultSet rs = st.executeQuery("SELECT 1 FROM customer_type_discounts LIMIT 1")) {
            empty = !rs.next();
        }
        if (empty) {
            db.setAutoCommit(false);
            run(db, "/db/seed.sql");
            db.commit();
            db.setAutoCommit(true);
        }
        ready = true;
    }

    private static void run(Connection db, String script) throws SQLException {
        try (InputStream in = Database.class.getResourceAsStream(script); Statement st = db.createStatement()) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)^--.*$", "");
            for (String statement : sql.split(";\\s*(\\n|$)")) {
                if (!statement.isBlank()) st.execute(statement);
            }
        } catch (IOException e) {
            throw new SQLException("Cannot read " + script, e);
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }
}
