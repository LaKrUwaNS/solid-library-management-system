package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import com.library.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UserRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public UserRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public Optional<User> findByUsername(String username) {
        String sql = """
                SELECT u.user_id, u.username, u.password_hash, u.full_name,
                       u.role_id, r.role_name, u.is_active, u.created_at
                FROM users u
                JOIN roles r ON u.role_id = r.role_id
                WHERE LOWER(u.username) = LOWER(?)
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            LOGGER.error("Failed to look up user '{}'", username, ex);
            throw new DataAccessException("Failed to query user account.", ex);
        }
    }

    public List<User> findAll() {
        String sql = """
                SELECT u.user_id, u.username, u.password_hash, u.full_name,
                       u.role_id, r.role_name, u.is_active, u.created_at
                FROM users u
                JOIN roles r ON u.role_id = r.role_id
                ORDER BY u.user_id
                """;
        List<User> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load users", ex);
            throw new DataAccessException("Failed to load users.", ex);
        }
    }

    public Map<String, Integer> findAllRoles() {
        String sql = "SELECT role_id, role_name FROM roles ORDER BY role_name";
        Map<String, Integer> roles = new LinkedHashMap<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                roles.put(rs.getString("role_name"), rs.getInt("role_id"));
            }
            return roles;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load roles", ex);
            throw new DataAccessException("Failed to load roles.", ex);
        }
    }

    public User createUser(String username, String passwordHash, String fullName, int roleId) {
        String sql = """
                INSERT INTO users (username, password_hash, full_name, role_id, is_active)
                VALUES (?, ?, ?, ?, TRUE)
                RETURNING user_id
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, passwordHash);
            ps.setString(3, fullName.trim());
            ps.setInt(4, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return findByUsername(username).orElseThrow();
                }
            }
            throw new DataAccessException("User creation returned no ID.");
        } catch (SQLException ex) {
            LOGGER.error("Failed to create user '{}'", username, ex);
            throw new DataAccessException("Could not create user: " + ex.getMessage(), ex);
        }
    }

    public void setActiveStatus(int userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to update user status for userId={}", userId, ex);
            throw new DataAccessException("Could not update user status.", ex);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                rs.getInt("role_id"),
                rs.getString("role_name"),
                rs.getBoolean("is_active"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }
}
