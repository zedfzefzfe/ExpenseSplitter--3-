package com.expenseshare.util;

import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;

public class SessionManager {
    private static SessionManager instance;

    private User currentUser;
    private ExpenseGroup currentGroup;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public ExpenseGroup getCurrentGroup() {
        return currentGroup;
    }

    public void setCurrentGroup(ExpenseGroup currentGroup) {
        this.currentGroup = currentGroup;
    }
}
