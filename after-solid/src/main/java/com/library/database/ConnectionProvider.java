package com.library.database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * DIP abstraction for obtaining JDBC database connections.
 */
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;

    boolean testConnection();
}
