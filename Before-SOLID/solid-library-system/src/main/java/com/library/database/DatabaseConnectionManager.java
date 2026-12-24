package com.library.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Concrete JDBC connection manager for PostgreSQL.
 * Intentionally concrete in the initial design (demonstrates DIP opportunity later).
 */
public class DatabaseConnectionManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseConnectionManager.class);
    private final DatabaseConfig config;

    public DatabaseConnectionManager() {
        this(DatabaseConfig.load());
    }

    public DatabaseConnectionManager(DatabaseConfig config) {
        this.config = config;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                config.getJdbcUrl(),
                config.getUsername(),
                config.getPassword()
        );
    }

    public boolean testConnection() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("SELECT 1");
            return true;
        } catch (SQLException ex) {
            LOGGER.error("PostgreSQL connection test failed: {}", ex.getMessage(), ex);
            return false;
        }
    }
}
