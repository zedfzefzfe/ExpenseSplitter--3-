package com.expenseshare.ui.controllers;

import com.expenseshare.dao.GroupDAO;
import com.expenseshare.model.ExpenseGroup;
import com.expenseshare.model.User;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import javafx.animation.*;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupsController {

    @FXML
    private FlowPane groupsContainer;

    @FXML
    private VBox mainContentVBox; // Assuming we add an fx:id to the VBox inside ScrollPane

    private final GroupDAO groupDAO;

    public GroupsController() {
        this.groupDAO = new GroupDAO();
    }

    @FXML
    public void initialize() {
        loadGroups();
    }

    private void loadGroups() {
        User user = SessionManager.getInstance().getCurrentUser();
        if (user == null)
            return;

        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                List<ExpenseGroup> groups = groupDAO.getUserGroups(user.getId());
                Map<Integer, Double> balances = new HashMap<>();
                for (ExpenseGroup g : groups) {
                    balances.put(g.getId(), groupDAO.getUserBalanceInGroup(g.getId(), user.getId()));
                }
                Map<String, Object> result = new HashMap<>();
                result.put("groups", groups);
                result.put("balances", balances);
                return result;
            }
        };

        task.setOnSucceeded(e -> {
            Map<String, Object> data = task.getValue();
            @SuppressWarnings("unchecked")
            List<ExpenseGroup> groups = (List<ExpenseGroup>) data.get("groups");
            @SuppressWarnings("unchecked")
            Map<Integer, Double> balances = (Map<Integer, Double>) data.get("balances");
            displayGroups(groups, balances);
        });

        task.setOnFailed(e -> task.getException().printStackTrace());

        new Thread(task).start();
    }

    private void displayGroups(List<ExpenseGroup> groups, Map<Integer, Double> balances) {
        if (groupsContainer == null)
            return;
        groupsContainer.getChildren().clear();

        if (groups.isEmpty()) {
            // Find parent to replace content with empty state
            Parent parent = groupsContainer.getParent();
            if (parent instanceof VBox) {
                VBox container = (VBox) parent;
                container.getChildren().remove(groupsContainer);
                container.getChildren().add(createEmptyState());
            }
            return;
        }

        for (int i = 0; i < groups.size(); i++) {
            ExpenseGroup group = groups.get(i);
            double balance = balances.getOrDefault(group.getId(), 0.0);
            VBox card = createPremiumGroupCard(group, balance);
            groupsContainer.getChildren().add(card);

            // Staggered entry animation
            animateEntry(card, i * 100);
        }
    }

    private VBox createPremiumGroupCard(ExpenseGroup group, double balance) {
        VBox card = new VBox(20);
        card.setPadding(new Insets(32, 28, 32, 28));
        card.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 20px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 20px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 20, 0, 0, 8); " +
                        "-fx-cursor: hand;");
        card.setPrefWidth(340);
        card.setPrefHeight(280);

        // Top section: Gradient icon + members count badge
        HBox topSection = new HBox();
        topSection.setAlignment(Pos.CENTER_LEFT);

        // Large gradient icon with glow
        StackPane iconContainer = new StackPane();
        iconContainer.setPrefSize(64, 64);

        String gradient = generateGroupGradient(group.getId());
        String firstColor = extractFirstColor(gradient);
        iconContainer.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-background-radius: 18px; " +
                        "-fx-effect: dropshadow(gaussian, %s80, 20, 0.6, 0, 6);",
                gradient, firstColor));

        FontIcon icon = new FontIcon(getGroupIconLiteral(group.getName()));
        icon.setIconSize(28);
        icon.setIconColor(Color.WHITE);
        iconContainer.getChildren().add(icon);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Members count badge
        HBox membersBadge = new HBox(6);
        membersBadge.setAlignment(Pos.CENTER);
        membersBadge.setPadding(new Insets(6, 12, 6, 12));
        membersBadge.setStyle(
                "-fx-background-color: rgba(99, 102, 241, 0.1); " +
                        "-fx-border-color: #6366F120; " +
                        "-fx-border-width: 1; " +
                        "-fx-background-radius: 20px; " +
                        "-fx-border-radius: 20px;");

        FontIcon membersIcon = new FontIcon("fas-users");
        membersIcon.setIconSize(12);
        membersIcon.setIconColor(Color.web("#6366F1"));

        Label membersCount = new Label(group.getMemberCount() + " Members");
        membersCount.setStyle(
                "-fx-font-size: 13px; " +
                        "-fx-font-weight: 700; " +
                        "-fx-text-fill: #6366F1;");

        membersBadge.getChildren().addAll(membersIcon, membersCount);
        topSection.getChildren().addAll(iconContainer, spacer, membersBadge);

        // Group name
        Label groupName = new Label(group.getName());
        groupName.setStyle(
                "-fx-font-size: 24px; " +
                        "-fx-font-weight: 800; " +
                        "-fx-text-fill: #F1F5F9;");

        // Group description
        Label description = new Label(
                group.getDescription() != null && !group.getDescription().isEmpty() ? group.getDescription()
                        : "Shared expenses group");
        description.setWrapText(true);
        description.setMaxHeight(40);
        description.setStyle(
                "-fx-font-size: 14px; " +
                        "-fx-text-fill: #94A3B8;");

        // Balance section with colored indicator
        HBox balanceSection = new HBox(12);
        balanceSection.setAlignment(Pos.CENTER_LEFT);
        balanceSection.setPadding(new Insets(16, 0, 0, 0));
        balanceSection.setStyle(
                "-fx-border-color: #334155; " +
                        "-fx-border-width: 1 0 0 0;");

        VBox balanceInfo = new VBox(2);
        HBox.setHgrow(balanceInfo, Priority.ALWAYS);

        Label balanceLabel = new Label("YOUR BALANCE");
        balanceLabel.setStyle(
                "-fx-font-size: 11px; " +
                        "-fx-text-fill: #64748B; " +
                        "-fx-font-weight: 800; -fx-letter-spacing: 0.5px;");

        String balanceColor = balance > 0.01 ? "#10B981" : balance < -0.01 ? "#EF4444" : "#94A3B8";
        String balanceText = balance > 0.01 ? "You get back" : balance < -0.01 ? "You owe" : "Settled up";

        Label balanceAmount = new Label(String.format("$%.2f", Math.abs(balance)));
        balanceAmount.setStyle(String.format(
                "-fx-font-family: 'JetBrains Mono'; " +
                        "-fx-font-size: 22px; " +
                        "-fx-font-weight: 900; " +
                        "-fx-text-fill: %s; ",
                balanceColor));

        Label balanceStatus = new Label(balanceText.toUpperCase());
        balanceStatus.setStyle(String.format(
                "-fx-font-size: 11px; " +
                        "-fx-font-weight: 800; " +
                        "-fx-text-fill: %s;",
                balanceColor));

        balanceInfo.getChildren().addAll(balanceLabel, balanceAmount, balanceStatus);

        // Quick stats
        VBox statsBox = new VBox(2);
        statsBox.setAlignment(Pos.CENTER_RIGHT);

        Label totalExpenses = new Label(group.getTotalExpenses() + " expenses");
        totalExpenses.setStyle(
                "-fx-font-size: 12px; " +
                        "-fx-text-fill: #94A3B8;");

        Label totalAmount = new Label(String.format("$%.0f Total", group.getTotalAmount()));
        totalAmount.setStyle(
                "-fx-font-size: 14px; " +
                        "-fx-text-fill: #CBD5E1; " +
                        "-fx-font-weight: 700;");

        statsBox.getChildren().addAll(totalExpenses, totalAmount);
        balanceSection.getChildren().addAll(balanceInfo, statsBox);

        card.getChildren().addAll(topSection, groupName, description, balanceSection);

        // HOVER ANIMATIONS
        card.setOnMouseEntered(e -> {
            card.setStyle(String.format(
                    "-fx-background-color: #1E293B; " +
                            "-fx-background-radius: 20px; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 20px; " +
                            "-fx-effect: dropshadow(gaussian, %s60, 30, 0.7, 0, 10); " +
                            "-fx-cursor: hand;",
                    firstColor, firstColor));

            TranslateTransition tt = new TranslateTransition(Duration.millis(300), card);
            tt.setToY(-10);
            tt.play();

            ScaleTransition st = new ScaleTransition(Duration.millis(300), card);
            st.setToX(1.02);
            st.setToY(1.02);
            st.play();
        });

        card.setOnMouseExited(e -> {
            card.setStyle(
                    "-fx-background-color: #1E293B; " +
                            "-fx-background-radius: 20px; " +
                            "-fx-border-color: #334155; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 20px; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 20, 0, 0, 8); " +
                            "-fx-cursor: hand;");

            TranslateTransition tt = new TranslateTransition(Duration.millis(300), card);
            tt.setToY(0);
            tt.play();

            ScaleTransition st = new ScaleTransition(Duration.millis(300), card);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });

        card.setOnMouseClicked(e -> handleGroupClick(group));

        return card;
    }

    private void animateEntry(Node node, double delay) {
        node.setOpacity(0);
        node.setTranslateY(40);

        FadeTransition ft = new FadeTransition(Duration.millis(600), node);
        ft.setToValue(1);

        TranslateTransition tt = new TranslateTransition(Duration.millis(600), node);
        tt.setToY(0);

        ParallelTransition pt = new ParallelTransition(ft, tt);
        pt.setDelay(Duration.millis(delay));
        pt.play();
    }

    private String generateGroupGradient(int groupId) {
        String[][] gradients = {
                { "#6366F1", "#8B5CF6" }, // Indigo to Purple
                { "#10B981", "#059669" }, // Emerald
                { "#F59E0B", "#D97706" }, // Amber
                { "#EF4444", "#DC2626" }, // Red
                { "#3B82F6", "#2563EB" }, // Blue
                { "#EC4899", "#DB2777" }, // Pink
                { "#14B8A6", "#0D9488" }, // Teal
        };

        String[] colors = gradients[Math.abs(groupId) % gradients.length];
        return String.format("linear-gradient(135deg, %s 0%%, %s 100%%)",
                colors[0], colors[1]);
    }

    private String extractFirstColor(String gradient) {
        // Extract #XXXXXX from linear-gradient(135deg, #XXXXXX 0%, ...)
        int firstHash = gradient.indexOf("#");
        if (firstHash != -1) {
            return gradient.substring(firstHash, firstHash + 7);
        }
        return "#6366F1";
    }

    private String getGroupIconLiteral(String groupName) {
        String lower = groupName.toLowerCase();
        if (lower.contains("travel") || lower.contains("trip") || lower.contains("vacation"))
            return "fas-plane";
        if (lower.contains("food") || lower.contains("dinner") || lower.contains("restaurant"))
            return "fas-utensils";
        if (lower.contains("home") || lower.contains("house") || lower.contains("rent"))
            return "fas-home";
        if (lower.contains("party") || lower.contains("event"))
            return "fas-gift";
        if (lower.contains("shopping"))
            return "fas-shopping-cart";
        if (lower.contains("car") || lower.contains("taxi"))
            return "fas-car";
        return "fas-users";
    }

    private VBox createEmptyState() {
        VBox emptyState = new VBox(32);
        emptyState.setAlignment(Pos.CENTER);
        emptyState.setPadding(new Insets(100, 50, 100, 50));
        emptyState.setMinWidth(800);

        StackPane iconBox = new StackPane();
        iconBox.setPrefSize(140, 140);
        iconBox.setStyle(
                "-fx-background-color: linear-gradient(135deg, #6366F1 0%, #8B5CF6 100%); " +
                        "-fx-background-radius: 40px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(99,102,241,0.6), 40, 0.7, 0, 10);");

        FontIcon icon = new FontIcon("fas-users");
        icon.setIconSize(60);
        icon.setIconColor(Color.WHITE);
        iconBox.getChildren().add(icon);

        Label emptyTitle = new Label("No groups yet");
        emptyTitle.setStyle("-fx-font-size: 32px; -fx-font-weight: 800; -fx-text-fill: #F1F5F9;");

        Label emptyMessage = new Label(
                "Create your first group to start sharing expenses with friends and tracking balances efficiently.");
        emptyMessage.setWrapText(true);
        emptyMessage.setMaxWidth(450);
        emptyMessage.setTextAlignment(TextAlignment.CENTER);
        emptyMessage.setStyle("-fx-font-size: 16px; -fx-text-fill: #94A3B8; -fx-line-spacing: 5px;");

        Button createFirstBtn = new Button("CREATE YOUR FIRST GROUP");
        createFirstBtn.setOnAction(e -> handleCreateGroup());
        createFirstBtn.setStyle(
                "-fx-background-color: #6366F1; " +
                        "-fx-text-fill: white; " +
                        "-fx-font-size: 14px; " +
                        "-fx-font-weight: 800; " +
                        "-fx-padding: 18px 40px; " +
                        "-fx-background-radius: 12px; " +
                        "-fx-cursor: hand; " +
                        "-fx-effect: dropshadow(gaussian, rgba(99,102,241,0.5), 15, 0, 0, 6);");

        emptyState.getChildren().addAll(iconBox, emptyTitle, emptyMessage, createFirstBtn);

        // Pulse animation
        ScaleTransition pulse = new ScaleTransition(Duration.millis(1500), iconBox);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.1);
        pulse.setToY(1.1);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.play();

        return emptyState;
    }

    private void handleGroupClick(ExpenseGroup group) {
        SessionManager.getInstance().setCurrentGroup(group);
        SceneManager.getInstance().switchView(SceneManager.VIEW_GROUP_DETAIL);
    }

    @FXML
    private void handleCreateGroup() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/fxml/CreateGroupDialog.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("Create New Group");

            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

            stage.setScene(scene);
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.showAndWait();

            loadGroups();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
