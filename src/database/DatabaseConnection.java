package database;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections to the MySQL database (medical_transcription_db).
 * Configuration priority:
 *   1. Programmatic override via configure(...)
 *   2. Environment variables (MTS_DB_URL, MTS_DB_USER, MTS_DB_PASSWORD)
 *   3. config.properties in the project root
 *   4. Default local MySQL settings
 */
public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/medical_transcription_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static String url = DEFAULT_URL;
    private static String username = DEFAULT_USER;
    private static String password = DEFAULT_PASSWORD;
    private static boolean initialized = false;

    private DatabaseConnection() {
        // Private constructor prevents instantiation of utility class
    }

    /**
     * Loads configuration from config.properties and environment variables once.
     */
    private static synchronized void loadConfigurationIfNeeded() {
        if (initialized) {
            return;
        }

        Properties props = new Properties();
        String[] candidatePaths = {"config.properties", "MedicalTranscriptionSystem/config.properties"};
        for (String path : candidatePaths) {
            try (FileInputStream fis = new FileInputStream(path)) {
                props.load(fis);
                break;
            } catch (IOException ignored) {
                // Try next path or fall back to environment/defaults
            }
        }

        url = props.getProperty("db.url", DEFAULT_URL).trim();
        username = props.getProperty("db.username", DEFAULT_USER).trim();
        password = props.getProperty("db.password", DEFAULT_PASSWORD);

        String envUrl = System.getenv("MTS_DB_URL");
        String envUser = System.getenv("MTS_DB_USER");
        String envPass = System.getenv("MTS_DB_PASSWORD");

        if (envUrl != null && !envUrl.isBlank()) {
            url = envUrl.trim();
        }
        if (envUser != null && !envUser.isBlank()) {
            username = envUser.trim();
        }
        if (envPass != null) {
            password = envPass;
        }

        initialized = true;
    }

    /**
     * Allows setting database connection credentials programmatically at runtime.
     */
    public static synchronized void configure(String customUrl, String customUsername, String customPassword) {
        if (customUrl != null && !customUrl.isBlank()) {
            url = customUrl.trim();
        }
        if (customUsername != null && !customUsername.isBlank()) {
            username = customUsername.trim();
        }
        if (customPassword != null) {
            password = customPassword;
        }
        initialized = true;
    }

    /**
     * Opens and returns a fresh JDBC Connection to MySQL.
     * Callers should close it using try-with-resources.
     *
     * @return active JDBC Connection
     * @throws SQLException if driver is missing or connection fails
     */
    public static Connection getConnection() throws SQLException {
        loadConfigurationIfNeeded();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "MySQL JDBC Driver not found. Ensure mysql-connector-j JAR is in lib/ and on the classpath.", e);
        }
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Tests whether a valid database connection can be established.
     *
     * @return true if connection succeeds, false otherwise
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public static String getUrl() {
        loadConfigurationIfNeeded();
        return url;
    }

    public static String getUsername() {
        loadConfigurationIfNeeded();
        return username;
    }
}
