package edu.college.helpdesk.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Utility class providing reusable JDBC connections to the MySQL database.
 *
 * <p>Configuration and credentials are automatically resolved with the following priority:
 * <ol>
 *   <li>JVM System properties ({@code -Ddb.url=...}, {@code -Ddb.user=...}, {@code -Ddb.password=...})</li>
 *   <li>Environment variables ({@code DB_URL}, {@code DB_USER}, {@code DB_PASSWORD})</li>
 *   <li>Local working directory file ({@code ./db.properties})</li>
 *   <li>Classpath resource ({@code /db.properties})</li>
 *   <li>Default fallback values for local development ({@code helpdesk_db} on {@code localhost:3306})</li>
 * </ol>
 *
 * Passwords and sensitive credentials are never hardcoded and never logged or printed.
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/helpdesk_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static final String PROPERTIES_FILENAME = "db.properties";

    private DatabaseConnection() {
        // Prevent instantiation of static utility class
    }

    /**
     * Obtains a new JDBC database connection.
     * The caller is responsible for closing the connection using try-with-resources.
     *
     * @return active {@link Connection}
     * @throws SQLException if connection fails or credentials are invalid
     */
    public static Connection getConnection() throws SQLException {
        String url = getResolvedUrl();
        String user = getResolvedUser();
        String password = getResolvedPassword();

        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Resolves the database JDBC URL. Safe to display or log.
     *
     * @return active JDBC URL string
     */
    public static String getResolvedUrl() {
        // 1. System property
        String sysUrl = System.getProperty("db.url");
        if (sysUrl != null && !sysUrl.isBlank()) {
            return sysUrl.trim();
        }

        // 2. Environment variable
        String envUrl = System.getenv("DB_URL");
        if (envUrl != null && !envUrl.isBlank()) {
            return envUrl.trim();
        }

        // 3. Properties file
        Properties props = loadProperties();
        String fileUrl = props.getProperty("db.url");
        if (fileUrl != null && !fileUrl.isBlank()) {
            return fileUrl.trim();
        }

        // 4. Default fallback
        return DEFAULT_URL;
    }

    /**
     * Resolves the database username. Safe to display or log.
     *
     * @return database username
     */
    public static String getResolvedUser() {
        // 1. System property
        String sysUser = System.getProperty("db.user");
        if (sysUser != null && !sysUser.isBlank()) {
            return sysUser.trim();
        }

        // 2. Environment variable
        String envUser = System.getenv("DB_USER");
        if (envUser != null && !envUser.isBlank()) {
            return envUser.trim();
        }

        // 3. Properties file
        Properties props = loadProperties();
        String fileUser = props.getProperty("db.user");
        if (fileUser != null && !fileUser.isBlank()) {
            return fileUser.trim();
        }

        // 4. Default fallback
        return DEFAULT_USER;
    }

    /**
     * Resolves the database password. Never log, print, or expose this value.
     *
     * @return database password string
     */
    private static String getResolvedPassword() {
        // 1. System property
        String sysPass = System.getProperty("db.password");
        if (sysPass != null) {
            return sysPass;
        }

        // 2. Environment variable
        String envPass = System.getenv("DB_PASSWORD");
        if (envPass != null) {
            return envPass;
        }

        // 3. Properties file
        Properties props = loadProperties();
        String filePass = props.getProperty("db.password");
        if (filePass != null) {
            return filePass;
        }

        // 4. Default fallback
        return DEFAULT_PASSWORD;
    }

    /**
     * Loads database configuration properties from file or classpath if available.
     *
     * @return loaded Properties object, or empty Properties if not found
     */
    private static Properties loadProperties() {
        Properties props = new Properties();

        // Check local working directory first (e.g. ./db.properties)
        File localFile = new File(PROPERTIES_FILENAME);
        if (localFile.exists() && localFile.isFile()) {
            try (InputStream in = new FileInputStream(localFile)) {
                props.load(in);
                return props;
            } catch (IOException ignored) {
                // Fall through to classpath loading
            }
        }

        // Check classpath (e.g. target/classes/db.properties or src/main/resources/db.properties)
        try (InputStream in = DatabaseConnection.class.getClassLoader().getResourceAsStream(PROPERTIES_FILENAME)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // Retain empty properties if loading fails
        }

        return props;
    }
}
