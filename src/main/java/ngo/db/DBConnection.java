package ngo.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Reads configuration from an external file (config/db.properties) and provides connections. */
public final class DBConnection {
    // Allows overriding the path at runtime: java -Ddb.config=D:/cfg/db.properties ...
    private static final String CONFIG_PATH = System.getProperty("db.config", "config/db.properties");
    private static final Properties PROPS = load();

    private DBConnection() { }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(CONFIG_PATH)) {
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read database configuration file: " + CONFIG_PATH, e);
        }
        return p;
    }

    public static String getUrl() {
        return PROPS.getProperty("db.url");
    }

    public static String getUser() {
        return PROPS.getProperty("db.user");
    }

    public static String getPassword() {
        return PROPS.getProperty("db.password");
    }

    /** Connects directly to MySQL server without selecting a database (used to CREATE DATABASE). */
    public static Connection getServerConnection() throws SQLException {
        String fullUrl = getUrl();
        int slashIdx = fullUrl.indexOf('/', "jdbc:mysql://".length());
        int queryIdx = fullUrl.indexOf('?');

        String baseUrl;
        String params = "";
        if (slashIdx != -1) {
            baseUrl = fullUrl.substring(0, slashIdx + 1);
            if (queryIdx != -1 && queryIdx > slashIdx) {
                params = fullUrl.substring(queryIdx);
            }
        } else {
            baseUrl = fullUrl;
        }
        return DriverManager.getConnection(baseUrl + params, getUser(), getPassword());
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(getUrl(), getUser(), getPassword());
    }
}
