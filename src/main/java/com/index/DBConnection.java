package com.index;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // Remove the static connection - create a new connection each time
    private static final String DB_URL = "jdbc:mysql://localhost:3306/train";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "Karthi@2911";
    
    static {
        try {
            // Load JDBC driver once
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC Driver not found.");
            e.printStackTrace();
        }
    }
    
    public static Connection getConnection() {
        try {
            // Create a new connection each time
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (SQLException e) {
            System.err.println("Failed to establish database connection.");
            e.printStackTrace();
            return null;
        }
    }
    
    // Remove the closeConnection method as we'll handle closing in servlets
}