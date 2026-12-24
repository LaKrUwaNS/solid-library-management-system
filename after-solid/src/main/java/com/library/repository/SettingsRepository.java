package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(SettingsRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public SettingsRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public Map<String, String> loadAllSettings() {
        String sql = "SELECT setting_key, setting_value FROM library_settings ORDER BY setting_key";
        Map<String, String> settings = new LinkedHashMap<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                settings.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
            return settings;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load library settings", ex);
            throw new DataAccessException("Failed to load application settings.", ex);
        }
    }

    public void saveSettings(Map<String, String> updatedSettings) {
        String sql = """
                INSERT INTO library_settings (setting_key, setting_value, updated_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (setting_key) DO UPDATE
                SET setting_value = EXCLUDED.setting_value,
                    updated_at = CURRENT_TIMESTAMP
                """;
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<String, String> entry : updatedSettings.entrySet()) {
                    ps.setString(1, entry.getKey());
                    ps.setString(2, entry.getValue() != null ? entry.getValue().trim() : "");
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to save library settings", ex);
            throw new DataAccessException("Failed to save application settings.", ex);
        }
    }
}
