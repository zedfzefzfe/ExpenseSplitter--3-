package com.expenseshare.dao;

import com.expenseshare.model.User;
import com.expenseshare.util.DBConnection;
import com.expenseshare.util.DatabaseException;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.Optional;

/**
 * Data Access Object for User operations.
 */
public class UserDAO {

    /**
     * Registers a new user with hashed password.
     * 
     * @param username The username
     * @param email    The email address
     * @param password The plain text password
     * @return The created User object
     * @throws DatabaseException if an error occurs
     */
    public User register(String username, String email, String password) throws DatabaseException {
        String sql = "INSERT INTO users (username, email, password_hash) VALUES (?, ?, ?)";
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, username);
            stmt.setString(2, email);
            stmt.setString(3, hashedPassword);

            int affectedRows = stmt.executeUpdate();

            if (affectedRows == 0) {
                throw new DatabaseException("Creating user failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return new User(generatedKeys.getInt(1), username, email, hashedPassword);
                } else {
                    throw new DatabaseException("Creating user failed, no ID obtained.");
                }
            }

        } catch (SQLException e) {
            throw new DatabaseException("Error registering user", e);
        }
    }

    public Optional<User> findByEmail(String email) throws DatabaseException {
        String sql = "SELECT * FROM users WHERE email = ?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setUsername(rs.getString("username"));
                    user.setEmail(rs.getString("email"));
                    user.setCreatedAt(rs.getTimestamp("created_at"));
                    return Optional.of(user);
                }
            }

        } catch (SQLException e) {
            throw new DatabaseException("Error finding user by email", e);
        }
        return Optional.empty();
    }

    /**
     * Authenticates a user.
     * 
     * @param email    The email address
     * @param password The plain text password
     * @return Optional containing the User if authenticated, empty otherwise
     * @throws DatabaseException if an error occurs
     */
    public Optional<User> login(String email, String password) throws DatabaseException {
        String sql = "SELECT * FROM users WHERE email = ?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (BCrypt.checkpw(password, storedHash)) {
                        User user = new User();
                        user.setId(rs.getInt("id"));
                        user.setUsername(rs.getString("username"));
                        user.setEmail(rs.getString("email"));
                        user.setPasswordHash(storedHash);
                        user.setCreatedAt(rs.getTimestamp("created_at"));
                        return Optional.of(user);
                    }
                }
            }

        } catch (SQLException e) {
            throw new DatabaseException("Error logging in", e);
        }
        return Optional.empty();
    }
}
