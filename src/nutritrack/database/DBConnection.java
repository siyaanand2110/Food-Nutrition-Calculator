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

<<<<<<< HEAD
    private static final String HOST = "localhost";
    private static final String PORT = "3306";
    private static final String DB_NAME = "nutritrack_db";
    private static final String URL = configuredUrl();
=======
    // Database connection parameters - customize according to your local MySQL setup
    private static final String URL = setting("NUTRITRACK_DB_URL", "nutritrack.db.url",
            "jdbc:mysql://localhost:3306/nutritrack_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    // Environment variables and JVM properties keep credentials out of frontend/source files.
    private static String user = setting("NUTRITRACK_DB_USER", "nutritrack.db.user",
            setting("DB_USER", "db.user", "root"));
    private static String password = setting("NUTRITRACK_DB_PASSWORD", "nutritrack.db.password",
            setting("DB_PASSWORD", "db.password", ""));
>>>>>>> 1731b05 (Add Member 3 features and verification files)

    private static volatile String user = configuredValue("NUTRITRACK_DB_USER", "DB_USER", "root");
    private static volatile String password = configuredValue("NUTRITRACK_DB_PASSWORD", "DB_PASSWORD", "");

<<<<<<< HEAD
=======
    private static String setting(String environment, String property, String fallback) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) value = System.getenv(environment);
        return value == null || value.isBlank() ? fallback : value;
    }

    // Prevent direct instantiation (Utility / Singleton Pattern)
>>>>>>> 1731b05 (Add Member 3 features and verification files)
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
<<<<<<< HEAD
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, user, password);
=======
            if (connection == null || connection.isClosed()) {
                // Ensure MySQL JDBC Driver is registered
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, user, password);
                System.out.println("[DBConnection] Connected successfully to database: " + safeDatabaseLabel());
            }
>>>>>>> 1731b05 (Add Member 3 features and verification files)
        } catch (ClassNotFoundException e) {
            System.err.println("[DBConnection ERROR] MySQL JDBC Driver not found. Ensure the connector jar is on the classpath.");
            throw new SQLException("MySQL JDBC Driver missing: " + e.getMessage(), e);
        } catch (SQLException e) {
<<<<<<< HEAD
            System.err.println("[DBConnection ERROR] Could not connect to the configured MySQL database.");
            System.err.println("[DBConnection ERROR] Message: " + e.getMessage());
=======
            System.err.println("[DBConnection ERROR] Could not connect to the configured MySQL database (" + safeDatabaseLabel() + ").");
            System.err.println("[DBConnection ERROR] SQLState=" + e.getSQLState() + ", errorCode=" + e.getErrorCode());
>>>>>>> 1731b05 (Add Member 3 features and verification files)
            throw e;
        }
    }

<<<<<<< HEAD
    /** Tests database availability without modifying data. */
=======
    private static String safeDatabaseLabel() {
        int slash = URL.lastIndexOf('/');
        return slash < 0 ? "configured database" : URL.substring(slash + 1).split("[?]", 2)[0];
    }

    /**
     * Safely closes the active database connection.
     */
    public static synchronized void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                    System.out.println("[DBConnection] Database connection closed.");
                }
            } catch (SQLException e) {
                System.err.println("[DBConnection ERROR] Error while closing connection: " + e.getMessage());
            } finally {
                connection = null;
            }
        }
    }

    /**
     * Tests whether the database connection can be established.
     *
     * @return true if connection succeeds, false otherwise
     */
>>>>>>> 1731b05 (Add Member 3 features and verification files)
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
