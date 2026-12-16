package nutritrack.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Creates JDBC connections using developer-specific configuration. */
public final class DBConnection {
    private static final String HOST = "localhost";
    private static final String PORT = "3306";
    private static final String DB_NAME = "nutritrack_db";
    private static final Map<String, String> LOCAL_CONFIG = loadLocalConfig();
    private static final String URL = configuredUrl();
    private static volatile String user = configuredValue("NUTRITRACK_DB_USER", "DB_USER", "root");
    private static volatile String password = configuredValue("NUTRITRACK_DB_PASSWORD", "DB_PASSWORD", "abhiram@2025");

    private DBConnection() { }

    private static String configuredUrl() {
        String configured = firstNonBlank(
                System.getProperty("NUTRITRACK_DB_URL"), System.getenv("NUTRITRACK_DB_URL"),
                System.getProperty("DB_URL"), System.getenv("DB_URL"),
                LOCAL_CONFIG.get("NUTRITRACK_DB_URL"), LOCAL_CONFIG.get("DB_URL"));
        if (configured != null) return configured;
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB_NAME
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    private static String configuredValue(String primary, String legacy, String fallback) {
        String configured = firstNonBlank(
                System.getProperty(primary), System.getenv(primary),
                System.getProperty(legacy), System.getenv(legacy),
                LOCAL_CONFIG.get(primary), LOCAL_CONFIG.get(legacy));
        return configured == null ? fallback : configured;
    }

    private static Map<String, String> loadLocalConfig() {
        Map<String, String> values = new HashMap<>();
        for (Path path : new Path[]{Path.of(".env"), Path.of("src", "nutritrack", "database", ".env")}) {
            if (!Files.isRegularFile(path)) continue;
            try {
                for (String line : Files.readAllLines(path)) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                    int separator = trimmed.indexOf('=');
                    if (separator < 1) continue;
                    String key = trimmed.substring(0, separator).trim();
                    String value = trimmed.substring(separator + 1).trim();
                    if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'")))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    values.put(key, value);
                }
            } catch (IOException e) {
                System.err.println("[DBConnection] Could not read local database configuration from " + path + ".");
            }
        }
        return Collections.unmodifiableMap(values);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value.trim();
        }
        return null;
    }

    /** Opens a new connection. The caller owns and must close the returned connection. */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, user, password);
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver missing. Add Connector/J to the classpath.", e);
        } catch (SQLException e) {
            System.err.println("[DBConnection] Connection failed for database " + databaseName()
                    + " (SQLState=" + e.getSQLState() + ", errorCode=" + e.getErrorCode() + ").");
            throw e;
        }
    }

    /** Returns true only when the configured database accepts a connection. */
    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    /** Replaces credentials for subsequent connections; secrets are never logged. */
    public static void setCredentials(String newUser, String newPassword) {
        user = newUser == null ? "" : newUser.trim();
        password = newPassword == null ? "" : newPassword;
    }

    private static String databaseName() {
        int slash = URL.lastIndexOf('/');
        return slash < 0 ? DB_NAME : URL.substring(slash + 1).split("[?]", 2)[0];
    }
}
