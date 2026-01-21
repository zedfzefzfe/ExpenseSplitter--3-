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

public class RegisterController {

    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button registerButton;

    private final AuthService authService;

    public RegisterController() {
        this.authService = new AuthService();
    }

    @FXML
    public void initialize() {
        // Clear error on type
        usernameField.textProperty().addListener((obs, old, newVal) -> hideError());
        emailField.textProperty().addListener((obs, old, newVal) -> hideError());
        passwordField.textProperty().addListener((obs, old, newVal) -> hideError());
    }

    @FXML
    private void handleRegister() {
        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields");
            shakeInput(usernameField);
            return;
        }

        registerButton.setDisable(true);
        registerButton.setText("Creating Account...");

        Task<User> registerTask = new Task<User>() {
            @Override
            protected User call() throws Exception {
                return authService.register(username, email, password);
            }
        };

        registerTask.setOnSucceeded(e -> {
            registerButton.setDisable(false);
            registerButton.setText("Create Account");
            System.out.println("Registration Successful: " + registerTask.getValue().getUsername());
            // Optionally auto-login or go to login. For now, go to Login for safety or
            // Dashboard if auto-login logic existed.
            // Let's go to Dashboard implicitly assuming registration logs you in on
            // backend?
            // AuthService doesn't auto-set current user on register in the previous code I
            // saw.
            // Wait, checking AuthService...
            // It just returns userDAO.register, doesn't set currentUser.
            // So we should redirect to login or auto-login.
            // I'll redirect to Login with a success message? Or simple switch to Login.
            SceneManager.getInstance().switchView(SceneManager.VIEW_LOGIN);
        });

        registerTask.setOnFailed(e -> {
            registerButton.setDisable(false);
            registerButton.setText("Create Account");
            Throwable exception = registerTask.getException();
            String message = "Registration failed";
            if (exception instanceof ExpenseAppException) {
                message = exception.getMessage();
            }
            showError(message);
            shakeInput(passwordField);
        });

        new Thread(registerTask).start();
    }

    @FXML
    private void handleLogin() {
        SceneManager.getInstance().switchView(SceneManager.VIEW_LOGIN);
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
