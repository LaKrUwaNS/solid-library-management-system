package com.library.database;

import com.library.util.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Ensures the database has essential roles and an initial administrator account
 * without creating duplicate admins or inserting any demonstration business data.
 * <p>
 * Initial administrator credentials are read from environment variables:
 * {@code INITIAL_ADMIN_USERNAME} (defaults to {@code admin}) and
 * {@code INITIAL_ADMIN_PASSWORD} (required only when no ADMIN user exists yet).
 */
public final class AdminBootstrap {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminBootstrap.class);
    private final DatabaseConnectionManager connectionManager;

    public AdminBootstrap(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public void ensureInitialAdmin() {
        try (Connection conn = connectionManager.getConnection()) {
            ensureRoles(conn);

            if (hasAnyAdmin(conn)) {
                LOGGER.debug("Administrator account already exists; skipping initial bootstrap.");
                return;
            }

            String username = System.getenv("INITIAL_ADMIN_USERNAME");
            if (username == null || username.isBlank()) {
                username = "admin";
            }
            String password = System.getenv("INITIAL_ADMIN_PASSWORD");
            if (password == null || password.isBlank()) {
                LOGGER.warn("No ADMIN account exists and INITIAL_ADMIN_PASSWORD is not set. "
                        + "Set INITIAL_ADMIN_USERNAME and INITIAL_ADMIN_PASSWORD to bootstrap the initial admin.");
                return;
            }

            int adminRoleId = findRoleId(conn, "ADMIN");
            String hash = PasswordHasher.hash(password);
            String insertSql = """
                    INSERT INTO users (username, password_hash, full_name, role_id, is_active)
                    VALUES (?, ?, 'System Administrator', ?, TRUE)
                    ON CONFLICT (username) DO NOTHING
                    """;
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, username.trim());
                ps.setString(2, hash);
                ps.setInt(3, adminRoleId);
                ps.executeUpdate();
            }
            LOGGER.info("Initial administrator account '{}' created successfully.", username.trim());
        } catch (SQLException ex) {
            LOGGER.error("Failed during initial administrator bootstrap: {}", ex.getMessage(), ex);
        }
    }

    private void ensureRoles(Connection conn) throws SQLException {
        String sql = """
                INSERT INTO roles (role_name, description) VALUES
                    ('ADMIN', 'Full system access including settings and user management'),
                    ('LIBRARIAN', 'Daily catalog, member, borrowing, return, and fine operations')
                ON CONFLICT (role_name) DO NOTHING
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private boolean hasAnyAdmin(Connection conn) throws SQLException {
        String sql = """
                SELECT 1 FROM users u
                JOIN roles r ON u.role_id = r.role_id
                WHERE r.role_name = 'ADMIN'
                LIMIT 1
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    private int findRoleId(Connection conn, String roleName) throws SQLException {
        String sql = "SELECT role_id FROM roles WHERE role_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new IllegalStateException("Required role not found: " + roleName);
    }
}
