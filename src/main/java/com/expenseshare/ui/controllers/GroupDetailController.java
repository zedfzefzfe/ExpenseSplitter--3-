package com.expenseshare.ui.controllers;

import com.expenseshare.dao.ExpenseDAO;
import com.expenseshare.dao.GroupDAO;
import com.expenseshare.model.Expense;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;
import com.expenseshare.ui.components.ExpenseListCell;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.util.Callback;

import java.util.List;

public class GroupDetailController {

    @FXML
    private Label groupNameLabel;
    @FXML
    private Label groupDescLabel;
    @FXML
    private ListView<Expense> expenseListView;
    @FXML
    private ListView<User> membersListView;

    private ExpenseDAO expenseDAO;
    private GroupDAO groupDAO;
    private ExpenseGroup currentGroup;

    public GroupDetailController() {
        this.expenseDAO = new ExpenseDAO();
        this.groupDAO = new GroupDAO();
    }

    @FXML
    public void initialize() {
        this.currentGroup = SessionManager.getInstance().getCurrentGroup();
        if (currentGroup != null) {
            groupNameLabel.setText(currentGroup.getName());
            groupDescLabel.setText(currentGroup.getDescription());
            loadData();
        }

        // Set Custom Cell Factory for Expenses
        expenseListView.setCellFactory(new Callback<ListView<Expense>, ListCell<Expense>>() {
            @Override
            public ListCell<Expense> call(ListView<Expense> param) {
                return new ExpenseListCell();
            }
        });

        // Simple Member Cell
        membersListView.setCellFactory(param -> new ListCell<User>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getUsername()); // Should add Avatar later
                }
            }
        });
    }

    private void loadData() {
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                List<Expense> expenses = expenseDAO.getExpensesByGroup(currentGroup.getId());
                List<User> members = groupDAO.getGroupMembers(currentGroup.getId());

                Platform.runLater(() -> {
                    expenseListView.setItems(FXCollections.observableArrayList(expenses));
                    membersListView.setItems(FXCollections.observableArrayList(members));
                });
                return null;
            }
        };
        new Thread(task).start();
    }

    @FXML
    private void handleAddExpense() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/fxml/AddExpenseDialog.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("Add Expense to " + currentGroup.getName());

            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            stage.setScene(scene);
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.showAndWait();

            loadData(); // Refresh list after adding
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Error opening add expense dialog");
        }
    }

    @FXML
    private void handleSettleUp() {
        System.out.println("Open Settlement Dialog");
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    com.expenseshare.ExpenseSplitterFX.class.getResource("/fxml/SettlementDialog.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.initStyle(javafx.stage.StageStyle.TRANSPARENT);
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddMember() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/fxml/AddMemberDialog.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("Add Member to " + currentGroup.getName());

            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            stage.setScene(scene);
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.showAndWait();

            loadData(); // Refresh list after adding
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Error opening add member dialog");
        }
    }
}
