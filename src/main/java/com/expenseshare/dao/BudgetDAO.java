package com.expenseshare.dao;

import com.expenseshare.util.DBConnection;
import com.expenseshare.util.DatabaseException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BudgetDAO {

    public void setBudget(int userId, int categoryId, double limit) throws DatabaseException {
        String sql = "INSERT INTO budgets (user_id, category_id, monthly_limit) VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE monthly_limit = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, categoryId);
            stmt.setDouble(3, limit);
            stmt.setDouble(4, limit);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error setting budget", e);
        }
    }

    public List<BudgetInfo> getBudgetsWithSpending(int userId) throws DatabaseException {
        List<BudgetInfo> budgets = new ArrayList<>();
        String sql = "SELECT b.category_id, c.name, b.monthly_limit, " +
                "       (SELECT SUM(converted_amount) FROM expenses " +
                "        WHERE paid_by = b.user_id AND category_id = b.category_id " +
                "          AND MONTH(expense_date) = MONTH(CURRENT_DATE) " +
                "          AND YEAR(expense_date) = YEAR(CURRENT_DATE)) as spent " +
                "FROM budgets b " +
                "JOIN categories c ON b.category_id = c.id " +
                "WHERE b.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    budgets.add(new BudgetInfo(
                            rs.getString("name"),
                            rs.getDouble("spent"),
                            rs.getDouble("monthly_limit")));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching budgets", e);
        }
        return budgets;
    }

    public static class BudgetInfo {
        public String categoryName;
        public double spent;
        public double limit;

        public BudgetInfo(String categoryName, double spent, double limit) {
            this.categoryName = categoryName;
            this.spent = spent;
            this.limit = limit;
        }
    }
}
