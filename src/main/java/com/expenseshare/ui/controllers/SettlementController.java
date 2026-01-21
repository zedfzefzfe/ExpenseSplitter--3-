package com.expenseshare.ui.controllers;

import com.expenseshare.dao.ExpenseDAO;
import com.expenseshare.dao.GroupDAO;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class SettlementController {

    @FXML
    private ComboBox<User> payeeCombo;
    @FXML
    private TextField amountField;

    private final ExpenseDAO expenseDAO;
    private final GroupDAO groupDAO;
    private ExpenseGroup currentGroup;

    public SettlementController() {
        this.expenseDAO = new ExpenseDAO();
        this.groupDAO = new GroupDAO();
    }

    @FXML
    public void initialize() {
        currentGroup = SessionManager.getInstance().getCurrentGroup();
        setupPayeeCombo();
        loadMembers();
    }

    private void setupPayeeCombo() {
        payeeCombo.setCellFactory(param -> new ListCell<User>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getUsername() + " (" + item.getEmail() + ")");
                }
            }
        });

        payeeCombo.setConverter(new StringConverter<User>() {
            @Override
            public String toString(User user) {
                return user == null ? "" : user.getUsername();
            }

            @Override
            public User fromString(String string) {
                return null; // Not needed
            }
        });
    }

    private void loadMembers() {
        if (currentGroup == null)
            return;

        try {
            User currentUser = SessionManager.getInstance().getCurrentUser();
            List<User> members = groupDAO.getGroupMembers(currentGroup.getId());

            // Filter out current user (you don't pay yourself)
            List<User> others = members.stream()
                    .filter(u -> u.getId() != currentUser.getId())
                    .collect(Collectors.toList());

            payeeCombo.setItems(FXCollections.observableArrayList(others));
            if (!others.isEmpty()) {
                payeeCombo.setValue(others.get(0));
            }
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Error loading members");
        }
    }

    @FXML
    private void handlePay() {
        User payee = payeeCombo.getValue();
        String amountStr = amountField.getText();

        if (payee == null || amountStr.isEmpty()) {
            SceneManager.getInstance().showToast("Please select a person and amount");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            User currentUser = SessionManager.getInstance().getCurrentUser();

            expenseDAO.addSettlement(
                    currentGroup.getId(),
                    currentUser.getId(),
                    payee.getId(),
                    amount,
                    currentGroup.getBaseCurrency());

            SceneManager.getInstance().showToast("Settlement recorded!");
            closeDialog();
        } catch (NumberFormatException e) {
            SceneManager.getInstance().showToast("Invalid amount");
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Failed to record settlement");
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private void closeDialog() {
        Stage stage = (Stage) amountField.getScene().getWindow();
        stage.close();
    }
}
