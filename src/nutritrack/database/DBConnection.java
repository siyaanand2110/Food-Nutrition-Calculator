package nutritrack.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages JDBC connections to the NutriTrack MySQL database.
 * Configure the URL, username, and password through environment variables or
 * Java system properties so each developer can use their own local database.
 */
public class DBConnection {

    private static final String HOST = "localhost";
    private static final String PORT = "3306";
    private static final String DB_NAME = "nutritrack_db";
    private static final String URL = configuredUrl();

    private static volatile String user = configuredValue("NUTRITRACK_DB_USER", "DB_USER", "root");
    private static volatile String password = configuredValue("NUTRITRACK_DB_PASSWORD", "DB_PASSWORD", "");

    private DBConnection() { }

    private static String configuredUrl() {
        String configured = firstNonBlank(
                System.getProperty("NUTRITRACK_DB_URL"),
                System.getenv("NUTRITRACK_DB_URL"),
                System.getProperty("DB_URL"),
                System.getenv("DB_URL"));
        if (configured != null) return configured;
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB_NAME
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    private static String configuredValue(String primaryName, String legacyName, String defaultValue) {
        String configured = firstNonBlank(
                System.getProperty(primaryName),
                System.getenv(primaryName),
                System.getProperty(legacyName),
                System.getenv(legacyName));
        return configured == null ? defaultValue : configured;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value.trim();
        }
        return null;
    }

    /** Opens a JDBC connection. The caller is responsible for closing it. */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, user, password);
        } catch (ClassNotFoundException e) {
            System.err.println("[DBConnection ERROR] MySQL JDBC Driver not found. Ensure the connector jar is on the classpath.");
            throw new SQLException("MySQL JDBC Driver missing: " + e.getMessage(), e);
        } catch (SQLException e) {
            System.err.println("[DBConnection ERROR] Could not connect to the configured MySQL database.");
            System.err.println("[DBConnection ERROR] Message: " + e.getMessage());
            throw e;
        }
    }

    /** Tests database availability without modifying data. */
    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /** Allows the application to change credentials at runtime. */
    public static void setCredentials(String newUser, String newPassword) {
        user = newUser == null ? "" : newUser;
        password = newPassword == null ? "" : newPassword;
    }
}
