package com.expenseshare.dao;

import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;
import com.expenseshare.util.DBConnection;
import com.expenseshare.util.DatabaseException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Group operations.
 */
public class GroupDAO {

    /**
     * Creates a new expense group.
     * 
     * @param group The group details
     * @return The created group with ID
     * @throws DatabaseException if an error occurs
     */
    public ExpenseGroup createGroup(ExpenseGroup group) throws DatabaseException {
        String sql = "INSERT INTO expense_groups (name, description, base_currency, created_by) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, group.getName());
            stmt.setString(2, group.getDescription());
            stmt.setString(3, group.getBaseCurrency());
            stmt.setInt(4, group.getCreatedBy());

            int affectedRows = stmt.executeUpdate();

            if (affectedRows == 0) {
                throw new DatabaseException("Creating group failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    group.setId(generatedKeys.getInt(1));
                    return group;
                } else {
                    throw new DatabaseException("Creating group failed, no ID obtained.");
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error creating group", e);
        }
    }

    public void addMemberToGroup(int groupId, int userId) throws DatabaseException {
        String sql = "INSERT INTO group_members (group_id, user_id) VALUES (?, ?)";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, groupId);
            stmt.setInt(2, userId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new DatabaseException("Error adding member to group", e);
        }
    }

    /**
     * Retrieves all groups a user is a member of.
     * 
     * @param userId The user ID
     * @return List of ExpenseGroup
     * @throws DatabaseException if an error occurs
     */
    public List<ExpenseGroup> getUserGroups(int userId) throws DatabaseException {
        List<ExpenseGroup> groups = new ArrayList<>();
        String sql = "SELECT g.*, " +
                "(SELECT COUNT(*) FROM group_members WHERE group_id = g.id) as member_count, " +
                "(SELECT COUNT(*) FROM expenses WHERE group_id = g.id) as total_expenses, " +
                "(SELECT COALESCE(SUM(converted_amount), 0) FROM expenses WHERE group_id = g.id) as total_amount " +
                "FROM expense_groups g " +
                "JOIN group_members gm ON g.id = gm.group_id " +
                "WHERE gm.user_id = ?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ExpenseGroup group = new ExpenseGroup();
                    group.setId(rs.getInt("id"));
                    group.setName(rs.getString("name"));
                    group.setDescription(rs.getString("description"));
                    group.setBaseCurrency(rs.getString("base_currency"));
                    group.setCreatedBy(rs.getInt("created_by"));
                    group.setCreatedAt(rs.getTimestamp("created_at"));
                    group.setMemberCount(rs.getInt("member_count"));
                    group.setTotalExpenses(rs.getInt("total_expenses"));
                    group.setTotalAmount(rs.getDouble("total_amount"));
                    groups.add(group);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching user groups", e);
        }
        return groups;
    }

    /**
     * Calculates the net balance for a user in a group.
     * Balance = (Sum of expenses paid by user) - (Sum of splits assigned to user)
     */
    public double getUserBalanceInGroup(int groupId, int userId) throws DatabaseException {
        String paidSql = "SELECT COALESCE(SUM(converted_amount), 0) FROM expenses WHERE group_id = ? AND paid_by = ?";
        String oweSql = "SELECT COALESCE(SUM(es.share_amount), 0) FROM expense_splits es " +
                "JOIN expenses e ON es.expense_id = e.id " +
                "WHERE e.group_id = ? AND es.user_id = ?";

        try (Connection conn = DBConnection.getConnection()) {
            double paid;
            double owe;

            try (PreparedStatement stmt = conn.prepareStatement(paidSql)) {
                stmt.setInt(1, groupId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    rs.next();
                    paid = rs.getDouble(1);
                }
            }

            try (PreparedStatement stmt = conn.prepareStatement(oweSql)) {
                stmt.setInt(1, groupId);
                stmt.setInt(2, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    rs.next();
                    owe = rs.getDouble(1);
                }
            }

            return paid - owe;
        } catch (SQLException e) {
            throw new DatabaseException("Error calculating user balance in group", e);
        }
    }

    /**
     * Get all members of a group.
     */
    public List<User> getGroupMembers(int groupId) throws DatabaseException {
        List<User> members = new ArrayList<>();
        String sql = "SELECT u.* FROM users u " +
                "JOIN group_members gm ON u.id = gm.user_id " +
                "WHERE gm.group_id = ?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setUsername(rs.getString("username"));
                    user.setEmail(rs.getString("email"));
                    members.add(user);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching group members", e);
        }
        return members;
    }
}
