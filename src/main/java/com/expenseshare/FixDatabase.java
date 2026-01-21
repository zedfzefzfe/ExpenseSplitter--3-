package com.expenseshare;

import com.expenseshare.util.DBConnection;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;

public class FixDatabase {
    public static void main(String[] args) {
        System.out.println("Attempting to fix database schema...");

        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement()) {

            // Attempt to add color column
            try {
                System.out.println("Adding 'color' column...");
                stmt.execute("ALTER TABLE categories ADD COLUMN color VARCHAR(7) DEFAULT '#00695c'");
                System.out.println("Success: Added 'color'");
            } catch (SQLException e) {
                System.out.println("Info: " + e.getMessage());
            }

            // Attempt to add icon_literal column
            try {
                System.out.println("Adding 'icon_literal' column...");
                stmt.execute("ALTER TABLE categories ADD COLUMN icon_literal VARCHAR(50) DEFAULT 'fas-tag'");
                System.out.println("Success: Added 'icon_literal'");
            } catch (SQLException e) {
                System.out.println("Info: " + e.getMessage());
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        System.out.println("Database fix attempt complete.");
    }
}
