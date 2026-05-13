package tn.esprit.utils;

import java.sql.Connection;

/**
 * BRIDGE CLASS: This class exists solely so Ahmed's Module-Destinations code
 * can compile and run using our integrated H2 database.
 */
public class MyConnection {
    private static MyConnection instance;

    private MyConnection() {}

    public static MyConnection getInstance() {
        if (instance == null) {
            instance = new MyConnection();
        }
        return instance;
    }

    // Trick Ahmed's code into using our DatabaseConnection
    public Connection getConnection() {
        return DatabaseConnection.getInstance().getConnection();
    }
}