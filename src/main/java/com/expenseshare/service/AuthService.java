package com.expenseshare.service;

import com.expenseshare.dao.UserDAO;
import com.expenseshare.model.User;
import com.expenseshare.util.ExpenseAppException;

import java.util.Optional;

/**
 * Service for Authentication operations.
 */
public class AuthService {
    private final UserDAO userDAO;
    private User currentUser;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    public User register(String username, String email, String password) throws ExpenseAppException {
        if (username == null || username.trim().isEmpty()) {
            throw new ExpenseAppException("Username cannot be empty");
        }
        if (password == null || password.length() < 6) {
            throw new ExpenseAppException("Password must be at least 6 characters");
        }
        return userDAO.register(username, email, password);
    }

    public User login(String email, String password) throws ExpenseAppException {
        Optional<User> userOpt = userDAO.login(email, password);
        if (userOpt.isPresent()) {
            currentUser = userOpt.get();
            return currentUser;
        } else {
            throw new ExpenseAppException("Invalid email or password");
        }
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }
}
