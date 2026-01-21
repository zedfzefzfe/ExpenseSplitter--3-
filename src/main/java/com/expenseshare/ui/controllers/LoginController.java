package com.expenseshare.ui.controllers;

import com.expenseshare.model.User;
import com.expenseshare.service.AuthService;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.ExpenseAppException;
import javafx.animation.TranslateTransition;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.Duration;

public class LoginController {

    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginButton;

    private final AuthService authService;

    public LoginController() {
        this.authService = new AuthService();
    }

    @FXML
    public void initialize() {
        // Clear error on type
        emailField.textProperty().addListener((obs, old, newVal) -> hideError());
        passwordField.textProperty().addListener((obs, old, newVal) -> hideError());
    }

    @FXML
    private void handleLogin() {
        System.out.println("Login button clicked");
        String email = emailField.getText();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields");
            shakeInput(emailField);
            return;
        }

        loginButton.setDisable(true);
        loginButton.setText("Signing in...");

        // Run in background to not freeze UI
        Task<User> loginTask = new Task<User>() {
            @Override
            protected User call() throws Exception {
                return authService.login(email, password);
            }
        };

        loginTask.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            loginButton.setText("Sign In");
            System.out.println("Login Successful: " + loginTask.getValue().getUsername());
            SceneManager.getInstance().showToast("Login Successful!");
            com.expenseshare.util.SessionManager.getInstance().setCurrentUser(loginTask.getValue());
            SceneManager.getInstance().switchView(SceneManager.VIEW_DASHBOARD);
        });

        loginTask.setOnFailed(e -> {
            loginButton.setDisable(false);
            loginButton.setText("Sign In");
            Throwable exception = loginTask.getException();
            exception.printStackTrace(); // Print stack trace to console

            String message = "Login failed";
            if (exception instanceof ExpenseAppException) {
                message = exception.getMessage();
            } else if (exception.getCause() != null) {
                message = exception.getCause().getMessage();
            }

            showError(message);
            shakeInput(passwordField);
        });

        new Thread(loginTask).start();
    }

    @FXML
    private void handleRegister() {
        SceneManager.getInstance().switchView(SceneManager.VIEW_REGISTER);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
    }

    private void shakeInput(javafx.scene.Node node) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(50), node);
        tt.setByX(5);
        tt.setCycleCount(6);
        tt.setAutoReverse(true);
        tt.play();
    }
}
