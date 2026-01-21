package com.expenseshare.util;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.Statement;
import java.util.stream.Collectors;

public class DatabaseInitializer {

    public static void initialize() {
        System.out.println("DEBUG: Running Database Initialization...");
        String sqlPath = "advanced_features.sql";

        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                BufferedReader reader = new BufferedReader(new FileReader(sqlPath))) {

            String fullSql = reader.lines().collect(Collectors.joining("\n"));

            // Split by semicolon but ignore inside strings if possible
            // Simple split for this specific script
            String[] statements = fullSql.split(";");

            for (String sql : statements) {
                String trimmed = sql.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    try {
                        System.out.println("DEBUG: Executing SQL: "
                                + trimmed.substring(0, Math.min(50, trimmed.length())) + "...");
                        stmt.execute(trimmed);
                    } catch (Exception e) {
                        System.err.println("WARNING: Error executing statement: " + e.getMessage());
                        // Continue if it's just "table exists"
                    }
                }
            }
            System.out.println("DEBUG: Database Initialization Complete.");

        } catch (IOException e) {
            System.err.println("ERROR: Could not read advanced_features.sql: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("ERROR: Database Initialization failed: " + e.getMessage());
        }
    }
}
