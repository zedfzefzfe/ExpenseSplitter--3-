package com.expenseshare.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Utility class for managing database connections using HikariCP.
 */
public class DBConnection {
    private static HikariDataSource dataSource;

    static {
        // Lazy initialization moved to getConnection() or explicit init
    }

    private static void initialize() {
        try {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(
                    "jdbc:mysql://localhost:3306/expense_splitter?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
            config.setUsername("root");
            config.setPassword("");
            config.setConnectionTimeout(5000);

            try {
                dataSource = new HikariDataSource(config);
                // Test connection
                dataSource.getConnection().close();
            } catch (Exception e) {
                // Connection failed, prompt user
                promptForCredentials(e.getMessage());
            }
        } catch (Exception e) {
            System.err.println("DB Initialization Error: " + e.getMessage());
            throw new RuntimeException("Database error: " + e.getMessage(), e);
        }
    }

    private static void promptForCredentials(String error) {
        javax.swing.JPanel panel = new javax.swing.JPanel(new java.awt.GridLayout(0, 1));
        javax.swing.JTextField userField = new javax.swing.JTextField("root");
        javax.swing.JPasswordField passField = new javax.swing.JPasswordField(10);

        panel.add(new javax.swing.JLabel("<html><body style='width: 350px; color: red;'><b>Connection Failed:</b><br>"
                + error + "</body></html>"));
        panel.add(new javax.swing.JLabel("1. Ensure MySQL is running."));
        panel.add(new javax.swing.JLabel("2. Ensure 'expense_splitter' database exists (run the SQL script)."));
        panel.add(new javax.swing.JLabel("Username:"));
        panel.add(userField);
        panel.add(new javax.swing.JLabel("Password:"));
        panel.add(passField);

        int result = javax.swing.JOptionPane.showConfirmDialog(null, panel, "Database Connection Settings",
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);

        if (result == javax.swing.JOptionPane.OK_OPTION) {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(
                    "jdbc:mysql://localhost:3306/expense_splitter?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
            config.setUsername(userField.getText());
            config.setPassword(new String(passField.getPassword()));
            config.setConnectionTimeout(5000);
            try {
                dataSource = new HikariDataSource(config);
                dataSource.getConnection().close();
            } catch (Exception ex) {
                promptForCredentials(ex.getMessage()); // Retry
            }
        } else {
            throw new RuntimeException("Database connection cancelled by user.");
        }
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            initialize();
        }
        return dataSource.getConnection();
    }

    public static void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}
