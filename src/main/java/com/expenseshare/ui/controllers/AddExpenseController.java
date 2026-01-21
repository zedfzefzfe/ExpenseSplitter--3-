package com.expenseshare.ui.controllers;

import com.expenseshare.dao.ExpenseDAO;
import com.expenseshare.dao.GroupDAO;
import com.expenseshare.model.Category;
import com.expenseshare.model.Expense;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.ExpenseSplit;
import com.expenseshare.model.User;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AddExpenseController {

    @FXML
    private TextField amountField;
    @FXML
    private ComboBox<String> currencyCombo;
    @FXML
    private TextField descriptionField;
    @FXML
    private ComboBox<Category> categoryCombo;
    @FXML
    private DatePicker datePicker;
    @FXML
    private ComboBox<ExpenseGroup> groupCombo;
    @FXML
    private VBox splitDetailsContainer;

    private final ExpenseDAO expenseDAO;
    private final GroupDAO groupDAO;
    private List<User> groupMembers;
    private ExpenseGroup currentGroup;
    private List<Category> allCategories;

    public AddExpenseController() {
        this.expenseDAO = new ExpenseDAO();
        this.groupDAO = new GroupDAO();
    }

    @FXML
    public void initialize() {
        datePicker.setValue(LocalDate.now());
        // Do NOT rely solely on session group, as it might be null.
        // We will set currentGroup based on specific selection logic in
        // loadInitialData.

        loadInitialData();

        // Listener for group changes to update members
        if (groupCombo != null) {
            groupCombo.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) {
                    currentGroup = newVal;
                    loadGroupMembers();
                    // Update currency if group changes? Usually yes.
                    if (currencyCombo != null) {
                        currencyCombo.setValue(newVal.getBaseCurrency());
                    }
                }
            });
        }
    }

    private void loadInitialData() {
        try {
            User currentUser = SessionManager.getInstance().getCurrentUser();

            // 0. Groups - CRITICAL FIX for global dashboard
            List<ExpenseGroup> userGroups = groupDAO.getUserGroups(currentUser.getId());
            groupCombo.setItems(FXCollections.observableArrayList(userGroups));

            ExpenseGroup sessionGroup = SessionManager.getInstance().getCurrentGroup();
            if (sessionGroup != null && userGroups.stream().anyMatch(g -> g.getId() == sessionGroup.getId())) {
                groupCombo.setValue(sessionGroup);
            } else if (!userGroups.isEmpty()) {
                // Default to first group
                groupCombo.setValue(userGroups.get(0));
            }

            // Set currentGroup from combo (triggers listener if set, but safe to set
            // manually if listener logic is tricky)
            currentGroup = groupCombo.getValue();
            if (currentGroup == null) {
                // User has no groups!
                // Disable save or show warning?
            }

            // 1. Currencies
            currencyCombo.setItems(FXCollections.observableArrayList("USD", "EUR", "GBP", "MAD"));
            if (currentGroup != null) {
                currencyCombo.setValue(currentGroup.getBaseCurrency());
            }

            // 2. Categories
            allCategories = expenseDAO.getCategories();
            categoryCombo.setItems(FXCollections.observableArrayList(allCategories));
            if (!allCategories.isEmpty())
                categoryCombo.setValue(allCategories.get(0));

            // 3. Group Members
            if (currentGroup != null) {
                loadGroupMembers();
            }

        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Error loading expense data");
        }
    }

    private void loadGroupMembers() {
        if (currentGroup == null)
            return;
        try {
            groupMembers = groupDAO.getGroupMembers(currentGroup.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSave() {
        String amountStr = amountField.getText();
        String title = descriptionField.getText();
        String currency = currencyCombo.getValue();
        LocalDate date = datePicker.getValue();

        // Check if group is selected
        if (currentGroup == null) {
            currentGroup = groupCombo.getValue();
        }

        if (amountStr.isEmpty() || title.isEmpty() || currentGroup == null) {
            SceneManager.getInstance().showToast("Please fill in all required fields (Amount, Title, Group)");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            User currentUser = SessionManager.getInstance().getCurrentUser();

            Expense expense = new Expense();
            expense.setGroupId(currentGroup.getId());
            expense.setTitle(title);
            expense.setAmount(amount);
            expense.setCurrency(currency);
            // Simulating conversion for now or using 1:1 if same as base
            expense.setConvertedAmount(amount);
            expense.setPaidBy(currentUser.getId());
            expense.setExpenseDate(Date.valueOf(date));
            expense.setRecurring(false);

            Category selectedCategory = categoryCombo.getValue();
            if (selectedCategory != null) {
                expense.setCategoryId(selectedCategory.getId());
            }

            // Equal Split logic
            List<ExpenseSplit> splits = new ArrayList<>();
            if (groupMembers != null && !groupMembers.isEmpty()) {
                BigDecimal share = amount.divide(new BigDecimal(groupMembers.size()), 4, RoundingMode.HALF_UP);
                for (User member : groupMembers) {
                    ExpenseSplit split = new ExpenseSplit();
                    split.setUserId(member.getId());
                    split.setShareAmount(share);
                    splits.add(split);
                }
            }

            expenseDAO.addExpense(expense, splits);
            expenseAdded = true;
            SceneManager.getInstance().showToast("Expense added successfully!");
            closeDialog();
        } catch (NumberFormatException e) {
            SceneManager.getInstance().showToast("Invalid amount format");
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Failed to save expense");
        }
    }

    @FXML
    private void handleCancel() {
        closeDialog();
    }

    private boolean expenseAdded = false;

    public boolean wasExpenseAdded() {
        return expenseAdded;
    }

    private void closeDialog() {
        Stage stage = (Stage) amountField.getScene().getWindow();
        stage.close();
    }
}
