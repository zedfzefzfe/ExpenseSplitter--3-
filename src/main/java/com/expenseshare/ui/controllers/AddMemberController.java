package com.expenseshare.ui.controllers;

import com.expenseshare.dao.GroupDAO;
import com.expenseshare.dao.UserDAO;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.Optional;

public class AddMemberController {

    @FXML
    private TextField emailField;
    @FXML
    private Label statusLabel;
    @FXML
    private Button addButton;

    private final UserDAO userDAO;
    private final GroupDAO groupDAO;
    private ExpenseGroup currentGroup;

    public AddMemberController() {
        this.userDAO = new UserDAO();
        this.groupDAO = new GroupDAO();
    }

    @FXML
    public void initialize() {
        currentGroup = SessionManager.getInstance().getCurrentGroup();
    }

    @FXML
    private void handleAdd() {
        String email = emailField.getText();
        if (email == null || email.trim().isEmpty()) {
            statusLabel.setText("Please enter an email");
            return;
        }

        if (currentGroup == null)
            return;

        addButton.setDisable(true);
        statusLabel.setText("Searching...");

        try {
            Optional<User> userOpt = userDAO.findByEmail(email);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                groupDAO.addMemberToGroup(currentGroup.getId(), user.getId());
                SceneManager.getInstance().showToast("User " + user.getUsername() + " added to group!");
                closeDialog();
            } else {
                statusLabel.setText("User not found.");
                addButton.setDisable(false);
            }
        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Error adding member.");
            addButton.setDisable(false);
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void closeDialog() {
        Stage stage = (Stage) emailField.getScene().getWindow();
        stage.close();
    }
}
