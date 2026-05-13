package tn.esprit.utils;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton JDBC connection manager.
 * Reads credentials from config.properties.
 * Supports both H2 (embedded) and MySQL.
 */
public class DatabaseConnection {

    private static DatabaseConnection instance;
    private Connection connection;

    private DatabaseConnection() {
        try {
            Properties props = new Properties();
            InputStream input = getClass()
                    .getClassLoader()
                    .getResourceAsStream("config.properties");

            if (input == null) {
                throw new RuntimeException(
                        "config.properties not found in resources."
                );
            }

            props.load(input);

            String url      = props.getProperty("db.url");
            String username = props.getProperty("db.username");
            String password = props.getProperty("db.password", "");

            // Auto-detect driver based on URL
            if (url.contains("h2")) {
                Class.forName("org.h2.Driver");
                System.out.println("[DB] Using H2 embedded driver.");
            } else {
                Class.forName("com.mysql.cj.jdbc.Driver");
                System.out.println("[DB] Using MySQL driver.");
            }

            this.connection = DriverManager.getConnection(url, username, password);
            System.out.println("[DB] Connected successfully to: " + url);

        } catch (IOException e) {
            throw new RuntimeException("[DB] Failed to read config.properties: " + e.getMessage(), e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("[DB] Driver not found. Check pom.xml.", e);
        } catch (SQLException e) {
            throw new RuntimeException(
                    "[DB] Connection failed: " + e.getMessage(), e
            );
        }
    }

    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                System.out.println("[DB] Connection lost. Reconnecting...");
                instance = null;
                instance = new DatabaseConnection();
                return instance.connection;
            }
        } catch (SQLException e) {
            throw new RuntimeException("[DB] Failed to check connection state: " + e.getMessage(), e);
        }
        return connection;
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("[DB] Connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error closing connection: " + e.getMessage());
        }
    }
}