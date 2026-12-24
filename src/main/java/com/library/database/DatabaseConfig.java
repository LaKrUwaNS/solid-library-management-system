package com.library.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Resolves PostgreSQL connection settings without hardcoding credentials.
 * Precedence: Java system properties (-Ddb.*) -> OS environment variables
 * -> local gitignored docker/.env -> classpath config/database.properties.
 */
public final class DatabaseConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseConfig.class);

    private final String jdbcUrl;
    private final String username;
    private final String password;

    public DatabaseConfig(String jdbcUrl, String username, String password) {
        this.jdbcUrl = jdbcUrl;
        this.username = username;
        this.password = password;
    }

    public static DatabaseConfig load() {
        Properties props = loadClasspathProperties();
        Map<String, String> dotEnv = loadDockerDotEnv();

        String host = firstNonBlank(
                System.getProperty("db.host"),
                System.getenv("DB_HOST"),
                props.getProperty("db.host"),
                "localhost"
        );
        String port = firstNonBlank(
                System.getProperty("db.port"),
                System.getenv("DB_PORT"),
                System.getenv("POSTGRES_PORT"),
                dotEnv.get("POSTGRES_PORT"),
                props.getProperty("db.port"),
                "5432"
        );
        String dbName = firstNonBlank(
                System.getProperty("db.name"),
                System.getenv("DB_NAME"),
                System.getenv("POSTGRES_DB"),
                dotEnv.get("POSTGRES_DB"),
                props.getProperty("db.name"),
                "library_db"
        );
        String url = firstNonBlank(
                System.getProperty("db.url"),
                System.getenv("DB_URL"),
                "jdbc:postgresql://" + host + ":" + port + "/" + dbName
        );
        String user = firstNonBlank(
                System.getProperty("db.user"),
                System.getenv("DB_USER"),
                System.getenv("POSTGRES_USER"),
                dotEnv.get("POSTGRES_USER"),
                props.getProperty("db.user"),
                "library_user"
        );
        String pass = firstNonBlank(
                System.getProperty("db.password"),
                System.getenv("DB_PASSWORD"),
                System.getenv("POSTGRES_PASSWORD"),
                dotEnv.get("POSTGRES_PASSWORD")
        );

        if (pass == null || pass.isBlank()) {
            throw new IllegalStateException(
                    "Database password is not configured. Set DB_PASSWORD / POSTGRES_PASSWORD "
                            + "or configure POSTGRES_PASSWORD in docker/.env.");
        }
        return new DatabaseConfig(url, user, pass);
    }

    private static Properties loadClasspathProperties() {
        Properties props = new Properties();
        try (InputStream in = DatabaseConfig.class.getResourceAsStream("/config/database.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ex) {
            LOGGER.warn("Could not read /config/database.properties: {}", ex.getMessage());
        }
        return props;
    }

    private static Map<String, String> loadDockerDotEnv() {
        Map<String, String> map = new HashMap<>();
        Path envPath = Path.of("docker", ".env");
        if (!Files.isRegularFile(envPath)) {
            return map;
        }
        try {
            for (String rawLine : Files.readAllLines(envPath, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq > 0) {
                    String key = line.substring(0, eq).trim();
                    String val = stripQuotes(line.substring(eq + 1).trim());
                    map.put(key, val);
                }
            }
        } catch (IOException ex) {
            LOGGER.warn("Could not read docker/.env: {}", ex.getMessage());
        }
        return map;
    }

    private static String stripQuotes(String value) {
        if ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'"))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static String firstNonBlank(String... candidates) {
        for (String c : candidates) {
            if (c != null && !c.isBlank()) {
                return c.trim();
            }
        }
        return null;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
