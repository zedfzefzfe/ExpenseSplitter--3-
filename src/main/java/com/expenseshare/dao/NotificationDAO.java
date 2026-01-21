package com.expenseshare.dao;

import com.expenseshare.util.DBConnection;
import com.expenseshare.util.DatabaseException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public void addNotification(int userId, String title, String message) throws DatabaseException {
        String sql = "INSERT INTO notifications (user_id, title, message) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, title);
            stmt.setString(3, message);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error adding notification", e);
        }
    }

    public List<NotificationInfo> getRecentNotifications(int userId, int limit) throws DatabaseException {
        List<NotificationInfo> notifications = new ArrayList<>();
        String sql = "SELECT id, title, message, is_read, created_at FROM notifications " +
                "WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    notifications.add(new NotificationInfo(
                            rs.getInt("id"),
                            rs.getString("title"),
                            rs.getString("message"),
                            rs.getBoolean("is_read"),
                            rs.getTimestamp("created_at")));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching notifications", e);
        }
        return notifications;
    }

    public int getUnreadCount(int userId) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next())
                    return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error counting unread notifications", e);
        }
        return 0;
    }

    public void markAllAsRead(int userId) throws DatabaseException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error marking notifications as read", e);
        }
    }

    public static class NotificationInfo {
        public int id;
        public String title;
        public String message;
        public boolean isRead;
        public Timestamp createdAt;

        public NotificationInfo(int id, String title, String message, boolean isRead, Timestamp createdAt) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.isRead = isRead;
            this.createdAt = createdAt;
        }
    }
}
