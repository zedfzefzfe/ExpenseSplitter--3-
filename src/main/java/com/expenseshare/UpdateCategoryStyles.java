package com.expenseshare;

import com.expenseshare.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class UpdateCategoryStyles {
    public static void main(String[] args) {
        System.out.println("Updating category styles...");

        String sql = "UPDATE categories SET color = ?, icon_literal = ? WHERE name = ?";

        // Map: Name -> {Color, Icon}
        Object[][] updates = {
                { "Food", "#FF6B6B", "fas-utensils" },
                { "Transport", "#4ECDC4", "fas-car" },
                { "Accommodation", "#FFD93D", "fas-home" },
                { "Entertainment", "#FFA07A", "fas-film" },
                { "Utilities", "#DDA15E", "fas-bolt" },
                { "Other", "#9B9B9B", "fas-ellipsis-h" }
        };

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (Object[] row : updates) {
                stmt.setString(1, (String) row[1]); // color
                stmt.setString(2, (String) row[2]); // icon
                stmt.setString(3, (String) row[0]); // name
                int affected = stmt.executeUpdate();
                if (affected > 0) {
                    System.out.println("Updated: " + row[0]);
                } else {
                    System.out.println("Skipped (not found): " + row[0]);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
