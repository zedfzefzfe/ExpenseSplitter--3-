package com.expenseshare.ui.controllers;

import com.expenseshare.service.AuthService;
import com.expenseshare.ui.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

public class SidebarController {

    @FXML
    private Button dashboardBtn;
    @FXML
    private Button groupsBtn;

    private final AuthService authService;

    public SidebarController() {
        this.authService = new AuthService();
    }

    @FXML
    private void goToDashboard() {
        SceneManager.getInstance().switchView(SceneManager.VIEW_DASHBOARD);
    }

    @FXML
    private void goToGroups() {
        SceneManager.getInstance().switchView(SceneManager.VIEW_GROUPS);
    }

    @FXML
    private void goToActivity() {
        // Since we don't have a dedicated ActivityView yet, we'll toast for now
        // or redirect to Dashboard which contains recent activity
        SceneManager.getInstance().switchView(SceneManager.VIEW_DASHBOARD);
        SceneManager.getInstance().showToast("Recent Activity view coming soon!");
    }

    @FXML
    private void handleLogout() {
        authService.logout();
        SceneManager.getInstance().switchView(SceneManager.VIEW_LOGIN);
    }
}
