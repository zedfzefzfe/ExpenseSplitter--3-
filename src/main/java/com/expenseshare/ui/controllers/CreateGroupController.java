package com.expenseshare.ui.controllers;

import com.expenseshare.dao.GroupDAO;
import com.expenseshare.dao.UserDAO;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CreateGroupController {

    @FXML
    private TextField nameField;
    @FXML
    private ComboBox<String> currencyCombo;
    @FXML
    private TextArea descriptionField;
    @FXML
    private TextField memberEmailField;
    @FXML
    private ListView<String> selectedMembersList;

    private final GroupDAO groupDAO;
    private final UserDAO userDAO;
    private final ObservableList<String> memberEmails = FXCollections.observableArrayList();
    private final List<User> membersToGroup = new ArrayList<>();

    public CreateGroupController() {
        this.groupDAO = new GroupDAO();
        this.userDAO = new UserDAO();
    }

    @FXML
    public void initialize() {
        selectedMembersList.setItems(memberEmails);
    }

    @FXML
    private void handleAddMember() {
        String email = memberEmailField.getText();
        if (email == null || email.trim().isEmpty()) {
            return;
        }

        // Check if already in list
        if (membersToGroup.stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email))) {
            SceneManager.getInstance().showToast("Member already added");
            return;
        }

        try {
            Optional<User> userOpt = userDAO.findByEmail(email);
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                memberEmails.add(user.getEmail() + " (" + user.getUsername() + ")");
                membersToGroup.add(user);
                memberEmailField.clear();
            } else {
                SceneManager.getInstance().showToast("User not found: " + email);
            }
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Error finding user");
        }
    }

    @FXML
    private void handleCreate() {
        String name = nameField.getText();
        String desc = descriptionField.getText();
        String currency = currencyCombo.getValue();

        if (name == null || name.trim().isEmpty()) {
            SceneManager.getInstance().showToast("Group name is required");
            return;
        }

        User currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            SceneManager.getInstance().showToast("Error: No user session found");
            return;
        }

        try {
            ExpenseGroup group = new ExpenseGroup();
            group.setName(name);
            group.setDescription(desc);
            group.setBaseCurrency(currency);
            group.setCreatedBy(currentUser.getId());

            // 1. Create the group in DB
            group = groupDAO.createGroup(group);

            // 2. Add the creator as a member
            groupDAO.addMemberToGroup(group.getId(), currentUser.getId());

            // 3. Add the invited members
            for (User member : membersToGroup) {
                if (member.getId() != currentUser.getId()) {
                    groupDAO.addMemberToGroup(group.getId(), member.getId());
                }
            }

            SceneManager.getInstance().showToast("Group '" + name + "' created!");
            closeDialog();
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Failed to create group");
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void closeDialog() {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }
}
