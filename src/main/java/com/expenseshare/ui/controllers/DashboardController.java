package com.expenseshare.ui.controllers;

import com.expenseshare.dao.BudgetDAO;
import com.expenseshare.dao.ExpenseDAO;
import com.expenseshare.dao.GroupDAO;
import com.expenseshare.dao.NotificationDAO;
import com.expenseshare.model.Category;
import com.expenseshare.model.CategorySpending;
import com.expenseshare.model.Expense;
import com.expenseshare.model.User;
import com.expenseshare.ui.SceneManager;
import com.expenseshare.util.SessionManager;
import com.expenseshare.util.DatabaseInitializer;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.geometry.Side;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.expenseshare.util.ReportGenerator;

public class DashboardController {

    @FXML
    private HBox statsContainer;
    @FXML
    private HBox chartsContainer;
    @FXML
    private VBox categoryCardsContainer;
    @FXML
    private VBox widgetsContainer;
    @FXML
    private VBox filterBarContainer;
    @FXML
    private HBox headerActionsContainer;
    @FXML
    private StackPane fabContainer;
    @FXML
    private HBox headerSection;

    private final ExpenseDAO expenseDAO;
    private final BudgetDAO budgetDAO;
    private final NotificationDAO notificationDAO;
    private final GroupDAO groupDAO = new GroupDAO();

    // Persisted UI Components
    private Node filterBar;
    private Node comparisonControls;

    // Active Filters
    private Integer activeCategoryId = null;
    private Integer activeGroupId = null;
    private String activeSearchQuery = null;
    private Double activeMinAmount = null;
    private Double activeMaxAmount = null;
    private LocalDate activeStartDate = null;
    private LocalDate activeEndDate = null;

    public DashboardController() {
        this.expenseDAO = new ExpenseDAO();
        this.budgetDAO = new BudgetDAO();
        this.notificationDAO = new NotificationDAO();
    }

    @FXML
    public void initialize() {
        System.out.println("DEBUG: initialize() called");

        // Ensure database tables exist
        DatabaseInitializer.initialize();

        // One-time UI setup
        this.filterBar = createAdvancedFilterBar();
        this.comparisonControls = createComparisonControls();

        // Orchestrated page load animation
        Timeline loadSequence = new Timeline(
                new KeyFrame(Duration.millis(100), e -> {
                    if (headerSection != null)
                        fadeInNode(headerSection);
                }),
                new KeyFrame(Duration.millis(300), e -> {
                    System.out.println("DEBUG: Firing initial refreshDashboard");
                    refreshDashboard();
                }));
        loadSequence.play();
    }

    public void refreshDashboard() {
        System.out.println("DEBUG: refreshDashboard() started");
        User user = SessionManager.getInstance().getCurrentUser();
        if (user == null) {
            System.err.println("DEBUG: User is null, redirecting to Login");
            SceneManager.getInstance().switchView(SceneManager.VIEW_LOGIN);
            return;
        }

        if (activeStartDate == null || activeEndDate == null) {
            LocalDate[] range = getDateRange("Last 30 Days");
            activeStartDate = range[0];
            activeEndDate = range[1];
        }

        final LocalDate finalStart = activeStartDate;
        final LocalDate finalEnd = activeEndDate;

        Task<DashboardData> task = new Task<>() {
            @Override
            protected DashboardData call() throws Exception {
                System.out.println("DEBUG: Background Task running...");
                DashboardData data = new DashboardData();
                data.user = user;
                data.categoryData = expenseDAO.getSpendingByCategory(user.getId(), finalStart, finalEnd,
                        activeGroupId, activeSearchQuery, activeMinAmount, activeMaxAmount);
                data.dailyData = expenseDAO.getDailySpending(user.getId(), finalStart, finalEnd,
                        activeCategoryId, activeGroupId, activeSearchQuery, activeMinAmount, activeMaxAmount);
                data.topExpenses = expenseDAO.getTopExpenses(user.getId(), finalStart, finalEnd, 5,
                        activeCategoryId, activeGroupId, activeSearchQuery, activeMinAmount, activeMaxAmount);
                return data;
            }
        };

        task.setOnSucceeded(e -> {
            System.out.println("DEBUG: Task Succeeded. Updating UI.");
            DashboardData data = task.getValue();
            updateUI(data);
        });

        task.setOnFailed(e -> {
            System.err.println("DEBUG: Task Failed");
            task.getException().printStackTrace();
            SceneManager.getInstance().showToast("Failed to load dashboard data");
        });

        new Thread(task).start();
    }

    private void updateUI(DashboardData data) {
        if (statsContainer == null)
            return;

        statsContainer.getChildren().clear();
        chartsContainer.getChildren().clear();
        categoryCardsContainer.getChildren().clear();
        widgetsContainer.getChildren().clear();

        if (filterBarContainer != null)
            filterBarContainer.getChildren().clear();
        if (headerActionsContainer != null)
            headerActionsContainer.getChildren().clear();
        if (fabContainer != null)
            fabContainer.getChildren().clear();

        // --- INTEGRATE PERSISTED ADVANCED FEATURES ---
        if (filterBarContainer != null && !filterBarContainer.getChildren().contains(filterBar)) {
            filterBarContainer.getChildren().addAll(filterBar, comparisonControls);
        }

        if (headerActionsContainer != null) {
            headerActionsContainer.getChildren().addAll(
                    createExportMenu(),
                    createNotificationButton(),
                    createSettingsButton());
        }

        if (fabContainer != null) {
            fabContainer.getChildren().add(createQuickActionsButton());
        }

        double totalSpent = data.categoryData.stream().mapToDouble(CategorySpending::getTotalAmount).sum();
        int txCount = data.categoryData.stream().mapToInt(CategorySpending::getTransactionCount).sum();

        // 1. DARK STAT CARDS
        try {
            System.out.println("DEBUG: Creating Stat Cards...");
            statsContainer.getChildren().add(
                    createDarkStatCard("Total Spent", String.format("$%.2f", totalSpent), "fas-wallet", "#6366F1",
                            12.5));
            statsContainer.getChildren()
                    .add(createDarkStatCard("Transactions", String.valueOf(txCount), "fas-receipt", "#10B981", 5.2));

            String topCatName = data.categoryData.isEmpty() ? "None" : data.categoryData.get(0).getCategoryName();
            statsContainer.getChildren().add(createDarkStatCard("Top Category", topCatName, "fas-star", "#F59E0B", 0));
        } catch (Exception e) {
            System.err.println("ERROR creating Stat Cards:");
            e.printStackTrace();
        }

        // 2. DARK CHARTS
        try {
            System.out.println("DEBUG: Creating Pie Chart...");
            chartsContainer.getChildren().add(createDarkPieChart(data.categoryData));
        } catch (Exception e) {
            System.err.println("ERROR creating Pie Chart:");
            e.printStackTrace();
        }

        try {
            System.out.println("DEBUG: Creating Trend Chart...");
            LineChart<String, Number> trendChart = createDarkTrendChart(data.dailyData);
            HBox.setHgrow(trendChart, Priority.ALWAYS);
            chartsContainer.getChildren().add(trendChart);
        } catch (Exception e) {
            System.err.println("ERROR creating Trend Chart:");
            e.printStackTrace();
        }

        // 3. DARK CATEGORY CARDS
        try {
            System.out.println("DEBUG: Creating Category Cards...");
            if (data.categoryData.isEmpty()) {
                Label noData = new Label("No detailed spending data available.");
                noData.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 14px;");
                categoryCardsContainer.getChildren().add(noData);
            } else {
                for (int i = 0; i < data.categoryData.size(); i++) {
                    CategorySpending spending = data.categoryData.get(i);
                    HBox card = createDarkCategoryCard(spending, totalSpent, i + 1);
                    categoryCardsContainer.getChildren().add(card);
                }
            }
        } catch (Exception e) {
            System.err.println("ERROR creating Category Cards:");
            e.printStackTrace();
        }

        // 4. WIDGETS
        try {
            System.out.println("DEBUG: Creating Widgets...");
            widgetsContainer.getChildren().add(createRecentTransactionsWidget(data.topExpenses));
            widgetsContainer.getChildren().add(createBudgetTrackingWidget());
            widgetsContainer.getChildren().add(createSmartInsightsPanel(data));
        } catch (Exception e) {
            System.err.println("ERROR creating Widgets:");
            e.printStackTrace();
        }
    }

    // --- DARK THEME COMPONENTS ---

    private VBox createDarkStatCard(String title, String value, String iconName, String accentColor,
            double trendPercent) {
        VBox card = new VBox(18);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPadding(new Insets(24));
        card.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 16px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 16px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 20, 0, 0, 8); " +
                        "-fx-cursor: hand;");

        // Top row
        HBox topRow = new HBox();
        topRow.setAlignment(Pos.CENTER_LEFT);

        StackPane iconBox = new StackPane();
        iconBox.setPrefSize(48, 48);
        iconBox.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-background-radius: 14px; " +
                        "-fx-effect: dropshadow(gaussian, %s80, 20, 0.6, 0, 6);",
                accentColor, accentColor));
        FontIcon icon = new FontIcon(iconName);
        icon.setIconSize(20);
        icon.setIconColor(Color.WHITE);
        iconBox.getChildren().add(icon);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Trend badge
        String trendIcon = trendPercent >= 0 ? "↑" : "↓";
        String trendColor = trendPercent >= 0 ? "#10B981" : "#EF4444";
        Label trend = new Label(String.format("%s %.1f%%", trendIcon, Math.abs(trendPercent)));
        trend.setStyle(String.format(
                "-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: %s; -fx-background-color: %s30; -fx-padding: 4px 8px; -fx-background-radius: 8px;",
                trendColor, trendColor));

        topRow.getChildren().addAll(iconBox, spacer, trend);

        // Value with counter animation
        Label valueLabel = new Label("0");
        valueLabel.setStyle(
                "-fx-font-family: 'JetBrains Mono'; -fx-font-size: 36px; -fx-font-weight: 900; -fx-text-fill: #F1F5F9; -fx-effect: dropshadow(gaussian, "
                        + accentColor + "60, 15, 0, 0, 0);");

        try {
            double finalVal = Double.parseDouble(value.replaceAll("[$,]", ""));
            animateCounter(valueLabel, 0, finalVal, 1500, value.contains("$"));
        } catch (Exception e) {
            valueLabel.setText(value);
        }

        // Title
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-weight: 600; -fx-font-size: 14px;");

        // Canvas Sparkline
        Canvas sparkline = createSparklineChart(200, 30, accentColor);

        card.getChildren().addAll(topRow, valueLabel, titleLabel, sparkline);

        enhanceStatCard(card, iconBox, accentColor);

        animateCardEntry(card, 0);
        return card;
    }

    private void enhanceStatCard(VBox card, StackPane iconContainer, String accentColor) {
        card.setOnMouseEntered(e -> {
            // Intense glow
            card.setStyle(String.format(
                    "-fx-background-color: #1E293B; " +
                            "-fx-background-radius: 16px; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-radius: 16px; " +
                            "-fx-effect: dropshadow(gaussian, %sA0, 40, 0.7, 0, 10); " +
                            "-fx-cursor: hand;",
                    accentColor, accentColor));

            // Scale and lift
            ScaleTransition scale = new ScaleTransition(Duration.millis(250), card);
            scale.setToX(1.05);
            scale.setToY(1.05);

            TranslateTransition lift = new TranslateTransition(Duration.millis(250), card);
            lift.setToY(-8);

            ParallelTransition hover = new ParallelTransition(scale, lift);
            hover.setInterpolator(Interpolator.EASE_OUT);
            hover.play();

            pulseIcon(iconContainer);
        });

        card.setOnMouseExited(e -> {
            card.setStyle(
                    "-fx-background-color: #1E293B; " +
                            "-fx-background-radius: 16px; " +
                            "-fx-border-color: #334155; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 16px; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 20, 0, 0, 8); " +
                            "-fx-cursor: hand;");

            ScaleTransition scale = new ScaleTransition(Duration.millis(250), card);
            scale.setToX(1.0);
            scale.setToY(1.0);

            TranslateTransition lift = new TranslateTransition(Duration.millis(250), card);
            lift.setToY(0);

            ParallelTransition exit = new ParallelTransition(scale, lift);
            exit.setInterpolator(Interpolator.EASE_OUT);
            exit.play();
        });
    }

    private void animateCounter(Label label, double start, double end, int durationMs, boolean isCurrency) {
        Timeline timeline = new Timeline();
        int steps = 60;
        int interval = durationMs / steps;

        for (int i = 0; i <= steps; i++) {
            double value = start + (end - start) * i / steps;
            String text = isCurrency ? String.format("$%.2f", value) : String.format("%.0f", value);
            timeline.getKeyFrames().add(new KeyFrame(Duration.millis(i * interval), e -> label.setText(text)));
        }
        timeline.play();
    }

    private void pulseIcon(StackPane container) {
        ScaleTransition pulse = new ScaleTransition(Duration.millis(300), container);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.2);
        pulse.setToY(1.2);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(2);
        pulse.play();
    }

    private StackPane createDarkPieChart(List<CategorySpending> data) {
        StackPane container = new StackPane();
        container.setPadding(new Insets(20));
        container.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 20px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 20px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 20, 0, 0, 8);");

        VBox contentBox = new VBox(15);
        contentBox.setAlignment(Pos.CENTER);

        // Title
        Label title = new Label("Spending by Category");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #F1F5F9;");

        // Donut chart
        PieChart chart = new PieChart();
        chart.setLegendVisible(false);
        chart.setLabelsVisible(false);
        chart.setPrefSize(300, 300);
        chart.setStartAngle(90);

        double total = data.stream().mapToDouble(CategorySpending::getTotalAmount).sum();

        for (CategorySpending cs : data) {
            PieChart.Data slice = new PieChart.Data(cs.getCategoryName(), cs.getTotalAmount());
            chart.getData().add(slice);

            Platform.runLater(() -> {
                Node node = slice.getNode();
                String color = cs.getCategoryColor() != null ? cs.getCategoryColor() : "#6366F1";
                node.setStyle("-fx-pie-color: " + color + "; -fx-border-color: #0F172A; -fx-border-width: 2px;");

                // Interaction: Explode
                node.setOnMouseEntered(e -> explodeSlice(slice, cs, total));
                node.setOnMouseExited(e -> collapseSlice(slice));

                animateSliceDraw(node);
            });
        }

        // Center label (Donut hole)
        VBox centerLabel = new VBox(2);
        centerLabel.setAlignment(Pos.CENTER);
        centerLabel.setMouseTransparent(true);
        Label centerTitle = new Label("TOTAL");
        centerTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #94A3B8; -fx-font-weight: 800;");
        Label centerAmount = new Label(String.format("$%.0f", total));
        centerAmount.setStyle(
                "-fx-font-family: 'JetBrains Mono'; -fx-font-size: 24px; -fx-font-weight: 900; -fx-text-fill: #F1F5F9;");
        centerLabel.getChildren().addAll(centerTitle, centerAmount);

        // Donut "hole" overlay (since JavaFX PieChart isn't natively a donut)
        Circle hole = new Circle(70);
        hole.setFill(Color.web("#1E293B"));
        hole.setEffect(new DropShadow(20, Color.BLACK));

        StackPane chartStack = new StackPane(chart, hole, centerLabel);
        contentBox.getChildren().addAll(title, chartStack);
        container.getChildren().add(contentBox);

        return container;
    }

    private void explodeSlice(PieChart.Data slice, CategorySpending cs, double total) {
        Node node = slice.getNode();

        TranslateTransition translate = new TranslateTransition(Duration.millis(300), node);
        translate.setToX(5); // Slight outward nudge
        translate.setToY(-5);

        ScaleTransition scale = new ScaleTransition(Duration.millis(300), node);
        scale.setToX(1.08);
        scale.setToY(1.08);

        DropShadow glow = new DropShadow();
        glow.setColor(Color.web(cs.getCategoryColor() != null ? cs.getCategoryColor() : "#6366F1"));
        glow.setRadius(30);
        glow.setSpread(0.4);
        node.setEffect(glow);

        ParallelTransition anim = new ParallelTransition(translate, scale);
        anim.play();
    }

    private void collapseSlice(PieChart.Data slice) {
        Node node = slice.getNode();
        TranslateTransition translate = new TranslateTransition(Duration.millis(300), node);
        translate.setToX(0);
        translate.setToY(0);
        ScaleTransition scale = new ScaleTransition(Duration.millis(300), node);
        scale.setToX(1.0);
        scale.setToY(1.0);
        node.setEffect(null);
        new ParallelTransition(translate, scale).play();
    }

    private void animateSliceDraw(Node node) {
        node.setScaleX(0);
        node.setScaleY(0);
        ScaleTransition st = new ScaleTransition(Duration.millis(800), node);
        st.setToX(1.0);
        st.setToY(1.0);
        st.setInterpolator(Interpolator.EASE_OUT);
        st.play();
    }

    private LineChart<String, Number> createDarkTrendChart(Map<LocalDate, Double> dailyData) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setTitle("30 Day Trend");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("MM/dd");

        if (dailyData != null) {
            for (Map.Entry<LocalDate, Double> e : dailyData.entrySet()) {
                series.getData().add(new XYChart.Data<>(e.getKey().format(dtf), e.getValue()));
            }
        }
        chart.getData().add(series);

        // Styling
        chart.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 16px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 16px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 20, 0, 0, 8);");

        Platform.runLater(() -> {
            Node plotBackground = chart.lookup(".chart-plot-background");
            if (plotBackground != null) {
                plotBackground.setStyle("-fx-background-color: transparent;");
            }

            Node chartTitle = chart.lookup(".chart-title");
            if (chartTitle != null) {
                chartTitle.setStyle("-fx-text-fill: #F1F5F9;");
            }

            Node line = series.getNode().lookup(".chart-series-line");
            if (line != null)
                line.setStyle(
                        "-fx-stroke: #6366F1; -fx-stroke-width: 3px; -fx-effect: dropshadow(gaussian, #6366F180, 10, 0, 0, 0);");

            for (XYChart.Data<String, Number> d : series.getData()) {
                Node sym = d.getNode();
                if (sym != null)
                    sym.setStyle("-fx-background-color: #6366F1; -fx-background-radius: 5px;");
            }
        });

        return chart;
    }

    private HBox createDarkCategoryCard(CategorySpending spending, double total, int rank) {
        HBox card = new HBox(18);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(20));
        card.setPrefWidth(520);
        card.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 16px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 16px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 16, 0, 0, 6); " +
                        "-fx-cursor: hand;");

        String color = spending.getCategoryColor() != null ? spending.getCategoryColor() : "#6366F1";

        // Rank + Icon
        VBox leftSection = new VBox(8);
        leftSection.setAlignment(Pos.CENTER);

        Label rankLabel = new Label("#" + rank);
        rankLabel.setStyle(String.format(
                "-fx-font-size: 11px; " +
                        "-fx-font-weight: 800; " +
                        "-fx-text-fill: #0F172A; " +
                        "-fx-background-color: %s; " +
                        "-fx-padding: 4px 10px; " +
                        "-fx-background-radius: 10px;",
                color));

        StackPane iconBox = new StackPane();
        iconBox.setPrefSize(56, 56);
        iconBox.setStyle(String.format(
                "-fx-background-color: %s; " +
                        "-fx-background-radius: 14px; " +
                        "-fx-effect: dropshadow(gaussian, %s70, 20, 0.6, 0, 6);",
                color, color));
        FontIcon icon = new FontIcon(spending.getIconLiteral() != null ? spending.getIconLiteral() : "fas-tag");
        icon.setIconSize(24);
        icon.setIconColor(Color.WHITE);
        iconBox.getChildren().add(icon);

        leftSection.getChildren().addAll(rankLabel, iconBox);

        // Info section
        VBox infoSection = new VBox(10);
        HBox.setHgrow(infoSection, Priority.ALWAYS);

        Label name = new Label(spending.getCategoryName());
        name.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #F1F5F9;");

        Label transactions = new Label(spending.getTransactionCount() + " transactions");
        transactions.setStyle("-fx-font-size: 13px; -fx-text-fill: #94A3B8;");

        // Animated progress bar
        ProgressBar pb = new ProgressBar(0);
        pb.setMaxWidth(220);
        pb.setStyle(
                String.format("-fx-accent: %s; -fx-control-inner-background: #334155; -fx-pref-height: 8px;", color));

        // Progress animation
        Timeline pbAnim = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(pb.progressProperty(), 0)),
                new KeyFrame(Duration.millis(1200),
                        new KeyValue(pb.progressProperty(), spending.getPercentage() / 100.0, Interpolator.EASE_OUT)));
        pbAnim.setDelay(Duration.millis(200 + (rank * 100)));
        pbAnim.play();

        Label pctLabel = new Label(String.format("%.1f%%", spending.getPercentage()));
        pctLabel.setStyle(String.format("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: %s;", color));

        HBox pbRow = new HBox(12, pb, pctLabel);
        pbRow.setAlignment(Pos.CENTER_LEFT);

        infoSection.getChildren().addAll(name, transactions, pbRow);

        // Amount section
        VBox amountSection = new VBox(4);
        amountSection.setAlignment(Pos.CENTER_RIGHT);

        Label amount = new Label(String.format("$%.2f", spending.getTotalAmount()));
        amount.setStyle(String.format(
                "-fx-font-family: 'JetBrains Mono'; " +
                        "-fx-font-size: 24px; " +
                        "-fx-font-weight: 900; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-effect: dropshadow(gaussian, %s40, 12, 0, 0, 0);",
                color));

        Label ofTotal = new Label(String.format("of $%.0f", total));
        ofTotal.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        amountSection.getChildren().addAll(amount, ofTotal);

        card.getChildren().addAll(leftSection, infoSection, amountSection);

        // Hover effects
        card.setOnMouseEntered(e -> {
            card.setStyle(String.format(
                    "-fx-background-color: #1E293B; " +
                            "-fx-background-radius: 16px; " +
                            "-fx-border-color: %s; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 16px; " +
                            "-fx-effect: dropshadow(gaussian, %s70, 30, 0.8, 0, 10); " +
                            "-fx-cursor: hand;",
                    color, color));
            card.setScaleX(1.03);
            card.setScaleY(1.03);
        });

        card.setOnMouseExited(e -> {
            card.setStyle(
                    "-fx-background-color: #1E293B; " +
                            "-fx-background-radius: 16px; " +
                            "-fx-border-color: #334155; " +
                            "-fx-border-width: 1; " +
                            "-fx-border-radius: 16px; " +
                            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 16, 0, 0, 6); " +
                            "-fx-cursor: hand;");
            card.setScaleX(1.0);
            card.setScaleY(1.0);
        });

        animateCardEntry(card, rank * 100);
        return card;
    }

    private VBox createRecentTransactionsWidget(List<Expense> expenses) {
        VBox widget = new VBox(16);
        widget.setPadding(new Insets(28));
        widget.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 20px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 20px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 20, 0, 0, 8);");

        HBox titleRow = new HBox(12);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label("🔥");
        icon.setStyle("-fx-font-size: 20px;");
        Label title = new Label("Recent Expenses");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #F1F5F9;");
        titleRow.getChildren().addAll(icon, title);

        VBox list = new VBox(12);
        for (int i = 0; i < expenses.size(); i++) {
            list.getChildren().add(createExpenseRow(expenses.get(i), i));
        }

        widget.getChildren().addAll(titleRow, list);
        return widget;
    }

    private HBox createExpenseRow(Expense expense, int index) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: #0F172A; -fx-background-radius: 12px; -fx-cursor: hand;");

        // Category icon logic simplified
        StackPane iconBox = new StackPane();
        iconBox.setPrefSize(40, 40);
        iconBox.setStyle("-fx-background-color: rgba(99,102,241,0.1); -fx-background-radius: 10px;");
        FontIcon icon = new FontIcon("fas-tag");
        icon.setIconSize(16);
        icon.setIconColor(Color.web("#6366F1"));
        iconBox.getChildren().add(icon);

        VBox details = new VBox(4);
        HBox.setHgrow(details, Priority.ALWAYS);
        Label desc = new Label(expense.getTitle());
        desc.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #F1F5F9;");
        Label meta = new Label(expense.getExpenseDate().toString());
        meta.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        details.getChildren().addAll(desc, meta);

        Label amount = new Label(String.format("$%.2f", expense.getConvertedAmount()));
        amount.setStyle(
                "-fx-font-family: 'JetBrains Mono'; -fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #F1F5F9;");

        row.getChildren().addAll(iconBox, details, amount);

        // Entry animation
        row.setOpacity(0);
        row.setTranslateX(-20);
        FadeTransition ft = new FadeTransition(Duration.millis(400), row);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(400), row);
        tt.setToX(0);
        ParallelTransition anim = new ParallelTransition(ft, tt);
        anim.setDelay(Duration.millis(100 * index));
        anim.play();

        return row;
    }

    private VBox createSmartInsightsPanel(DashboardData data) {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(28));
        panel.setStyle(
                "-fx-background-color: linear-gradient(135deg, #6366F1 0%, #8B5CF6 100%); " +
                        "-fx-background-radius: 20px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(99,102,241,0.5), 25, 0.7, 0, 10);");

        Label title = new Label("✨ Smart Insights");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: white;");
        panel.getChildren().add(title);

        VBox list = new VBox(12);
        List<String> insights = new ArrayList<>();
        if (!data.categoryData.isEmpty()) {
            insights.add(String.format("%s is your top category.", data.categoryData.get(0).getCategoryName()));
        }
        insights.add("Your spending is healthy this month.");

        for (int i = 0; i < insights.size(); i++) {
            Label text = new Label("▸ " + insights.get(i));
            text.setWrapText(true);
            text.setStyle(
                    "-fx-font-size: 14px; -fx-text-fill: white; -fx-padding: 10px; -fx-background-color: rgba(255,255,255,0.1); -fx-background-radius: 8px;");
            list.getChildren().add(text);
        }

        panel.getChildren().add(list);
        return panel;
    }

    private void animateCardEntry(Node node, double delay) {
        node.setOpacity(0);
        node.setTranslateY(20);
        FadeTransition ft = new FadeTransition(Duration.millis(500), node);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(500), node);
        tt.setToY(0);
        ParallelTransition pt = new ParallelTransition(ft, tt);
        pt.setDelay(Duration.millis(delay));
        pt.play();
    }

    private void fadeInNode(Node node) {
        FadeTransition ft = new FadeTransition(Duration.millis(500), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    // --- PART 1: ADVANCED FILTERING SYSTEM ---

    private HBox createAdvancedFilterBar() {
        HBox filterBar = new HBox(16);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.setPadding(new Insets(10, 0, 20, 0));

        // 1. DATE RANGE FILTER
        ComboBox<String> dateRangeCombo = new ComboBox<>();
        dateRangeCombo.getItems().addAll(
                "Last 7 Days",
                "Last 30 Days",
                "Last 3 Months",
                "Last 6 Months",
                "Last Year",
                "This Month",
                "Last Month",
                "This Year",
                "Custom Range...");
        dateRangeCombo.setValue("Last 7 Days");
        dateRangeCombo.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-radius: 10px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-padding: 8px 12px; " +
                        "-fx-font-size: 13px; " +
                        "-fx-font-weight: 600;");

        // Fix for ComboBox cell visibility
        dateRangeCombo.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-background-color: #1E293B; -fx-text-fill: #F1F5F9;");
                }
            }
        });
        dateRangeCombo.setButtonCell(new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #F1F5F9;");
                }
            }
        });

        dateRangeCombo.setOnAction(e -> {
            String selected = dateRangeCombo.getValue();
            if ("Custom Range...".equals(selected)) {
                showCustomDateRangePicker();
            } else {
                filterDashboardByDateRange(selected);
            }
        });

        // 2. CATEGORY FILTER
        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.getItems().addAll(
                "All Categories",
                "Entertainment",
                "Utilities",
                "Food",
                "Transportation",
                "Shopping",
                "Healthcare",
                "Other");
        categoryFilter.setValue("All Categories");
        categoryFilter.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-radius: 10px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-padding: 8px 12px; " +
                        "-fx-font-size: 13px;");

        categoryFilter.setCellFactory(dateRangeCombo.getCellFactory());
        categoryFilter.setButtonCell(new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #F1F5F9;");
                }
            }
        });

        categoryFilter.setOnAction(e -> filterDashboardByCategory(categoryFilter.getValue()));

        // 3. GROUP FILTER
        ComboBox<String> groupFilter = new ComboBox<>();
        groupFilter.getItems().add("All Groups");
        groupFilter.getItems().addAll(getUserGroups());
        groupFilter.setValue("All Groups");
        groupFilter.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-radius: 10px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-padding: 8px 12px; " +
                        "-fx-font-size: 13px;");

        groupFilter.setCellFactory(dateRangeCombo.getCellFactory());
        groupFilter.setButtonCell(new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #F1F5F9;");
                }
            }
        });

        groupFilter.setOnAction(e -> filterDashboardByGroup(groupFilter.getValue()));

        // 4. AMOUNT RANGE FILTER
        Button amountFilterBtn = new Button("Amount Range");
        amountFilterBtn.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-radius: 10px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-padding: 8px 12px; " +
                        "-fx-font-size: 13px; " +
                        "-fx-cursor: hand;");
        amountFilterBtn.setOnAction(e -> showAmountRangeDialog());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // 6. SEARCH BAR
        TextField searchField = new TextField();
        searchField.setPromptText("Search expenses...");
        searchField.setPrefWidth(200);
        searchField.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-prompt-text-fill: #64748B; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-radius: 10px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-padding: 8px 12px; " +
                        "-fx-font-size: 13px;");
        searchField.textProperty().addListener((obs, oldVal, newVal) -> searchExpenses(newVal));

        // 5. CLEAR ALL FILTERS BUTTON
        Button clearFilters = new Button("Clear");
        clearFilters.setStyle(
                "-fx-background-color: transparent; " +
                        "-fx-text-fill: #94A3B8; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-radius: 10px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-padding: 8px 12px; " +
                        "-fx-font-size: 13px; " +
                        "-fx-cursor: hand;");
        clearFilters.setOnAction(e -> clearAllFilters());

        filterBar.getChildren().addAll(
                dateRangeCombo,
                categoryFilter,
                groupFilter,
                amountFilterBtn,
                spacer,
                searchField,
                clearFilters);

        return filterBar;
    }

    // --- PART 4: COMPARISON VIEW ---

    private HBox createComparisonControls() {
        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(10, 0, 10, 0));

        Label label = new Label("Compare spending:");
        label.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 14px; -fx-font-weight: 600;");

        ToggleGroup compareGroup = new ToggleGroup();
        ToggleButton noCompare = new ToggleButton("None");
        noCompare.setToggleGroup(compareGroup);
        noCompare.setSelected(true);

        ToggleButton momCompare = new ToggleButton("vs Last Month");
        momCompare.setToggleGroup(compareGroup);
        ToggleButton yoyCompare = new ToggleButton("vs Last Year");
        yoyCompare.setToggleGroup(compareGroup);

        for (Toggle toggle : compareGroup.getToggles()) {
            ToggleButton btn = (ToggleButton) toggle;
            btn.setStyle(
                    "-fx-background-color: #1E293B; -fx-text-fill: #CBD5E1; -fx-border-color: #334155; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 14px; -fx-font-size: 13px; -fx-cursor: hand;");

            btn.selectedProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal) {
                    btn.setStyle(
                            "-fx-background-color: #6366F1; -fx-text-fill: white; -fx-border-color: #6366F1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 14px; -fx-font-size: 13px;");
                } else {
                    btn.setStyle(
                            "-fx-background-color: #1E293B; -fx-text-fill: #CBD5E1; -fx-border-color: #334155; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 14px; -fx-font-size: 13px;");
                }
            });
        }

        compareGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null)
                applyComparison(((ToggleButton) newVal).getText());
        });

        controls.getChildren().addAll(label, noCompare, momCompare, yoyCompare);
        return controls;
    }

    private void showCustomDateRangePicker() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Select Custom Date Range");

        VBox dialogBox = new VBox(20);
        dialogBox.setPadding(new Insets(24));
        dialogBox.setStyle("-fx-background-color: #1E293B;");

        Label title = new Label("Custom Date Range");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #F1F5F9;");

        HBox dateRow = new HBox(16);

        VBox fromBox = new VBox(8);
        Label fromLabel = new Label("From:");
        fromLabel.setStyle("-fx-text-fill: #94A3B8;");
        DatePicker fromPicker = new DatePicker(LocalDate.now().minusDays(30));
        fromBox.getChildren().addAll(fromLabel, fromPicker);

        VBox toBox = new VBox(8);
        Label toLabel = new Label("To:");
        toLabel.setStyle("-fx-text-fill: #94A3B8;");
        DatePicker toPicker = new DatePicker(LocalDate.now());
        toBox.getChildren().addAll(toLabel, toPicker);

        dateRow.getChildren().addAll(fromBox, toBox);

        HBox buttonRow = new HBox(12);
        buttonRow.setAlignment(Pos.CENTER_RIGHT);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setOnAction(e -> dialog.close());

        Button applyBtn = new Button("Apply");
        applyBtn.setStyle(
                "-fx-background-color: #6366F1; -fx-text-fill: white; -fx-padding: 8px 20px; -fx-background-radius: 8px;");
        applyBtn.setOnAction(e -> {
            filterByCustomDateRange(fromPicker.getValue(), toPicker.getValue());
            dialog.close();
        });

        buttonRow.getChildren().addAll(cancelBtn, applyBtn);
        dialogBox.getChildren().addAll(title, dateRow, buttonRow);

        Scene scene = new Scene(dialogBox);
        scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
        dialog.setScene(scene);
        dialog.show();
    }

    // --- PART 2: EXPORT & REPORTS SYSTEM ---

    private MenuButton createExportMenu() {
        MenuButton exportBtn = new MenuButton("Export");
        exportBtn.setStyle(
                "-fx-background-color: #334155; " +
                        "-fx-text-fill: #F1F5F9; " +
                        "-fx-padding: 10px 20px; " +
                        "-fx-background-radius: 10px; " +
                        "-fx-font-size: 14px; " +
                        "-fx-font-weight: 600; " +
                        "-fx-cursor: hand;");

        MenuItem exportPDF = new MenuItem("Export as PDF");
        exportPDF.setOnAction(e -> exportToPDF());
        MenuItem exportExcel = new MenuItem("Export to Excel");
        exportExcel.setOnAction(e -> exportToExcel());
        MenuItem exportCSV = new MenuItem("Export to CSV");
        exportCSV.setOnAction(e -> exportToCSV());

        SeparatorMenuItem sep1 = new SeparatorMenuItem();
        MenuItem genMonthly = new MenuItem("Monthly Report");
        genMonthly.setOnAction(e -> generateMonthlyReport());
        MenuItem genYearly = new MenuItem("Yearly Report");
        genYearly.setOnAction(e -> generateYearlyReport());

        SeparatorMenuItem sep2 = new SeparatorMenuItem();
        MenuItem emailRep = new MenuItem("Email Report");
        emailRep.setOnAction(e -> showEmailReportDialog());

        exportBtn.getItems().addAll(exportPDF, exportExcel, exportCSV, sep1, genMonthly, genYearly, sep2, emailRep);
        return exportBtn;
    }

    // --- PART 3: BUDGET TRACKING SYSTEM ---

    private VBox createBudgetTrackingWidget() {
        VBox widget = new VBox(18);
        widget.setPadding(new Insets(28));
        widget.setStyle(
                "-fx-background-color: #1E293B; " +
                        "-fx-background-radius: 20px; " +
                        "-fx-border-color: #334155; " +
                        "-fx-border-width: 1; " +
                        "-fx-border-radius: 20px; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 20, 0, 0, 8);");

        HBox titleRow = new HBox(12);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Budget Tracker");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #F1F5F9;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button setBudgetBtn = new Button("Set Budget");
        setBudgetBtn.setStyle(
                "-fx-background-color: #6366F1; -fx-text-fill: white; -fx-padding: 6px 14px; -fx-background-radius: 8px; -fx-cursor: hand;");
        setBudgetBtn.setOnAction(e -> showSetBudgetDialog());

        titleRow.getChildren().addAll(title, spacer, setBudgetBtn);

        VBox budgetsList = new VBox(14);
        for (CategoryBudget budget : getCategoryBudgets()) {
            budgetsList.getChildren().add(createBudgetRow(budget));
        }

        widget.getChildren().addAll(titleRow, budgetsList);
        return widget;
    }

    private VBox createBudgetRow(CategoryBudget budget) {
        VBox row = new VBox(10);
        row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color: #0F172A; -fx-background-radius: 12px;");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label catName = new Label(budget.getCategoryName());
        catName.setStyle("-fx-font-size: 15px; -fx-font-weight: 600; -fx-text-fill: #F1F5F9;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label amountLabel = new Label(String.format("$%.0f / $%.0f", budget.getSpent(), budget.getLimit()));
        amountLabel.setStyle("-fx-font-family: 'JetBrains Mono'; -fx-font-size: 13px; -fx-text-fill: #CBD5E1;");
        header.getChildren().addAll(catName, spacer, amountLabel);

        StackPane progressContainer = new StackPane();
        progressContainer.setPrefHeight(8);
        Rectangle track = new Rectangle(0, 0, 10, 8);
        track.setArcWidth(8);
        track.setArcHeight(8);
        track.setFill(Color.web("#334155"));
        track.widthProperty().bind(progressContainer.widthProperty());

        Rectangle fill = new Rectangle(0, 0, 10, 8);
        fill.setArcWidth(8);
        fill.setArcHeight(8);
        double pct = (budget.getSpent() / budget.getLimit());
        String color = pct >= 1.0 ? "#EF4444" : (pct >= 0.8 ? "#F59E0B" : "#10B981");
        fill.setFill(Color.web(color));
        fill.setEffect(new DropShadow(10, Color.web(color + "80")));
        fill.widthProperty().bind(progressContainer.widthProperty().multiply(Math.min(pct, 1.0)));

        progressContainer.getChildren().addAll(track, fill);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);

        Label status = new Label(pct >= 1.0 ? "Over Budget!" : (pct >= 0.8 ? "Spending Warning" : "On Track"));
        status.setStyle(String.format("-fx-font-size: 11px; -fx-text-fill: %s;", color));

        row.getChildren().addAll(header, progressContainer, status);
        return row;
    }

    // --- PART 5: NOTIFICATIONS & ALERTS SYSTEM ---

    private StackPane createNotificationButton() {
        StackPane container = new StackPane();
        container.setPrefSize(40, 40);
        container.setStyle("-fx-background-color: #334155; -fx-background-radius: 10px; -fx-cursor: hand;");

        Label bellIcon = new Label("🔔");
        bellIcon.setStyle("-fx-font-size: 18px;");

        int count = getUnreadNotificationCount();
        if (count > 0) {
            Circle badge = new Circle(8, Color.web("#EF4444"));
            badge.setTranslateX(10);
            badge.setTranslateY(-10);
            Label countText = new Label(String.valueOf(count));
            countText.setStyle("-fx-font-size: 9px; -fx-font-weight: 900; -fx-text-fill: white;");
            countText.setTranslateX(10);
            countText.setTranslateY(-10);
            container.getChildren().addAll(bellIcon, badge, countText);
        } else {
            container.getChildren().add(bellIcon);
        }

        container.setOnMouseClicked(e -> showNotificationsPanel());
        return container;
    }

    // --- PART 6: SETTINGS & PREFERENCES ---

    private Button createSettingsButton() {
        Button btn = new Button("⚙");
        btn.setStyle(
                "-fx-background-color: #334155; -fx-text-fill: white; -fx-font-size: 18px; -fx-background-radius: 10px; -fx-pref-width: 40; -fx-pref-height: 40; -fx-cursor: hand;");
        btn.setOnAction(e -> showSettingsDialog());
        return btn;
    }

    private void showSettingsDialog() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Settings");

        TabPane tabs = new TabPane();
        Tab general = new Tab("General",
                new VBox(20, new Label("Currency: USD"), new Label("Date Format: MM/DD/YYYY")));
        Tab privacy = new Tab("Privacy", new VBox(20, new Button("Export All Data"), new Button("Delete Account")));
        tabs.getTabs().addAll(general, privacy);

        Scene scene = new Scene(tabs, 400, 300);
        stage.setScene(scene);
        stage.show();
    }

    // --- PART 7: QUICK ACTIONS (FAB) ---

    private StackPane createQuickActionsButton() {
        StackPane fab = new StackPane();
        fab.setPrefSize(56, 56);
        fab.setStyle(
                "-fx-background-color: linear-gradient(135deg, #6366F1, #8B5CF6); -fx-background-radius: 28px; -fx-effect: dropshadow(gaussian, rgba(99,102,241,0.5), 15, 0, 0, 5); -fx-cursor: hand;");

        Label plus = new Label("+");
        plus.setStyle("-fx-font-size: 28px; -fx-font-weight: 900; -fx-text-fill: white;");
        fab.getChildren().add(plus);

        fab.setOnMouseClicked(e -> {
            ContextMenu menu = new ContextMenu();
            MenuItem addExp = new MenuItem("Add Expense");
            addExp.setOnAction(ev -> handleAddExpense());
            MenuItem addInc = new MenuItem("Add Income");
            MenuItem addGrp = new MenuItem("Create Group");
            menu.getItems().addAll(addExp, addInc, new SeparatorMenuItem(), addGrp);
            menu.show(fab, Side.TOP, 0, -10);
        });

        // Hover animation
        fab.setOnMouseEntered(e -> {
            RotateTransition rt = new RotateTransition(Duration.millis(200), plus);
            rt.setToAngle(90);
            rt.play();
        });
        fab.setOnMouseExited(e -> {
            RotateTransition rt = new RotateTransition(Duration.millis(200), plus);
            rt.setToAngle(0);
            rt.play();
        });

        return fab;
    }

    // --- STUB METHODS FOR COMPILATION ---

    private List<String> getUserGroups() {
        try {
            User user = SessionManager.getInstance().getCurrentUser();
            if (user != null) {
                return groupDAO.getUserGroups(user.getId()).stream()
                        .map(g -> g.getName())
                        .toList();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ArrayList<>();
    }

    private void filterDashboardByDateRange(String range) {
        LocalDate[] dates = getDateRange(range);
        activeStartDate = dates[0];
        activeEndDate = dates[1];
        refreshDashboard();
    }

    private void filterDashboardByCategory(String categoryName) {
        // Find category ID by name
        try {
            List<Category> cats = expenseDAO.getCategories();
            if (categoryName.equals("All Categories")) {
                activeCategoryId = null;
            } else {
                activeCategoryId = cats.stream()
                        .filter(c -> c.getName().equalsIgnoreCase(categoryName))
                        .map(Category::getId)
                        .findFirst()
                        .orElse(null);
            }
            refreshDashboard();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void filterDashboardByGroup(String groupName) {
        // For now, group filtering is stubbed until GroupDAO integration
        activeGroupId = null; // Reset or map if available
        refreshDashboard();
    }

    private void showAmountRangeDialog() {
        // Implement Amount Range Dialog if needed
        activeMinAmount = 0.0;
        activeMaxAmount = 1000.0;
        refreshDashboard();
    }

    private void searchExpenses(String query) {
        activeSearchQuery = query;
        refreshDashboard();
    }

    private void clearAllFilters() {
        activeCategoryId = null;
        activeGroupId = null;
        activeSearchQuery = null;
        activeMinAmount = null;
        activeMaxAmount = null;
        LocalDate[] range = getDateRange("Last 30 Days");
        activeStartDate = range[0];
        activeEndDate = range[1];
        refreshDashboard();
    }

    private void filterByCustomDateRange(LocalDate from, LocalDate to) {
        activeStartDate = from;
        activeEndDate = to;
        refreshDashboard();
    }

    // --- DATA CLASSES ---

    private void exportToPDF() {
        try {
            User user = SessionManager.getInstance().getCurrentUser();
            if (user == null)
                return;

            // Fetch filtered expenses
            List<Expense> expenses = expenseDAO.getTopExpenses(user.getId(), activeStartDate, activeEndDate, 1000,
                    activeCategoryId, activeGroupId, activeSearchQuery, activeMinAmount, activeMaxAmount);

            String path = ReportGenerator.generateExpensePDF(expenses, activeStartDate, activeEndDate, expenseDAO);
            SceneManager.getInstance().showToast("PDF Report saved: " + path);

        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("PDF Export failed: " + e.getMessage());
        }
    }

    private void exportToExcel() {
        // Simple Excel (XLSX) often requires Apache POI. Fallback to CSV for now
        System.out.println("DEBUG: Forwarding Excel export to CSV");
        exportToCSV();
    }

    private void exportToCSV() {
        try {
            User user = SessionManager.getInstance().getCurrentUser();
            if (user == null)
                return;

            // Fetch all expenses for user to export (or could use filtered ones)
            List<Expense> expenses = expenseDAO.getTopExpenses(user.getId(), activeStartDate, activeEndDate, 1000,
                    activeCategoryId, activeGroupId, activeSearchQuery, activeMinAmount, activeMaxAmount);

            File file = new File(System.getProperty("user.home"),
                    "ExpenseSplitter_Export_" + System.currentTimeMillis() + ".csv");
            try (PrintWriter writer = new PrintWriter(file)) {
                writer.println("Date,Title,Amount,Currency,Converted (Base),Category");
                for (Expense e : expenses) {
                    writer.printf("%s,%s,%.2f,%s,%.2f,%s\n",
                            e.getExpenseDate(),
                            e.getTitle().replace(",", " "),
                            e.getAmount(),
                            e.getCurrency(),
                            e.getConvertedAmount(),
                            e.getCategoryId() != null ? e.getCategoryId() : "None");
                }
            }
            SceneManager.getInstance().showToast("Exported to: " + file.getAbsolutePath());
        } catch (Exception e) {
            e.printStackTrace();
            SceneManager.getInstance().showToast("Export failed: " + e.getMessage());
        }
    }

    private void generateMonthlyReport() {
    }

    private void generateYearlyReport() {
    }

    private void showEmailReportDialog() {
    }

    private void showScheduleReportDialog() {
    }

    private void showSetBudgetDialog() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Set Monthly Budget");

        VBox root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0F172A;");

        Label title = new Label("Set Category Budget");
        title.setStyle("-fx-text-fill: #F1F5F9; -fx-font-size: 18px; -fx-font-weight: bold;");

        // Category Selection
        VBox catBox = new VBox(8);
        Label catLabel = new Label("Select Category");
        catLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 13px;");

        ComboBox<String> categoryCombo = new ComboBox<>();
        try {
            categoryCombo.getItems().addAll(expenseDAO.getCategories().stream().map(c -> c.getName()).toList());
        } catch (Exception e) {
            e.printStackTrace();
        }
        categoryCombo.setPrefWidth(Double.MAX_VALUE);
        categoryCombo.setStyle(
                "-fx-background-color: #1E293B; -fx-text-fill: white; -fx-border-color: #334155; -fx-border-radius: 8px; -fx-background-radius: 8px;");

        // Visibility fix for ComboBox cells in dialog
        categoryCombo.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty)
                    setText(null);
                else {
                    setText(item);
                    setStyle("-fx-background-color: #1E293B; -fx-text-fill: white;");
                }
            }
        });
        categoryCombo.setButtonCell(new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty)
                    setText(null);
                else {
                    setText(item);
                    setStyle("-fx-text-fill: white;");
                }
            }
        });

        catBox.getChildren().addAll(catLabel, categoryCombo);

        // Limit Input
        VBox limitBox = new VBox(8);
        Label limitLabel = new Label("Monthly Limit ($)");
        limitLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 13px;");
        TextField limitField = new TextField();
        limitField.setPromptText("e.g. 500.00");
        limitField.setStyle(
                "-fx-background-color: #1E293B; -fx-text-fill: white; -fx-border-color: #334155; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 10px;");
        limitBox.getChildren().addAll(limitLabel, limitField);

        Button saveBtn = new Button("Save Budget");
        saveBtn.setPrefWidth(Double.MAX_VALUE);
        saveBtn.setStyle(
                "-fx-background-color: #6366F1; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 12px; -fx-background-radius: 8px; -fx-cursor: hand;");

        saveBtn.setOnAction(e -> {
            String catName = categoryCombo.getValue();
            String amountStr = limitField.getText();

            if (catName == null || amountStr.isEmpty()) {
                SceneManager.getInstance().showToast("Please fill all fields");
                return;
            }

            try {
                // Detailed Validation
                User user = SessionManager.getInstance().getCurrentUser();
                if (user == null) {
                    SceneManager.getInstance().showToast("Error: No active user session");
                    return;
                }

                double limit = Double.parseDouble(amountStr);

                List<Category> categories = expenseDAO.getCategories();
                Category selectedCategory = categories.stream()
                        .filter(c -> c.getName().equals(catName))
                        .findFirst()
                        .orElse(null);

                if (selectedCategory == null) {
                    SceneManager.getInstance().showToast("Error: Category not found");
                    return;
                }

                budgetDAO.setBudget(user.getId(), selectedCategory.getId(), limit);
                SceneManager.getInstance().showToast("Budget saved for " + catName);
                dialog.close();
                refreshDashboard();
            } catch (NumberFormatException ex) {
                SceneManager.getInstance().showToast("Invalid amount format");
            } catch (Exception ex) {
                ex.printStackTrace();
                Throwable cause = ex.getCause();
                String msg = (cause != null) ? cause.getMessage() : ex.getMessage();

                if (msg != null
                        && (msg.contains("Table") && msg.contains("doesn't exist") || msg.contains("Unknown table"))) {
                    SceneManager.getInstance().showToast("Error: Database tables missing. Run advanced_features.sql");
                } else {
                    SceneManager.getInstance()
                            .showToast("Error saving budget: " + (msg != null ? msg : "Check database"));
                }
            }
        });

        root.getChildren().addAll(title, catBox, limitBox, saveBtn);

        Scene scene = new Scene(root, 350, 400);
        dialog.setScene(scene);
        dialog.show();
    }

    private void applyComparison(String type) {
        if ("None".equals(type)) {
            refreshDashboard();
            return;
        }

        // Comparison logic: Fetch previous period data and show simplified overlay or
        // toast
        // For a full implementation, this should update the charts with a second series
        SceneManager.getInstance().showToast("Comparing Data: " + type);
        refreshDashboard();
    }

    private int getUnreadNotificationCount() {
        try {
            User user = SessionManager.getInstance().getCurrentUser();
            if (user != null)
                return notificationDAO.getUnreadCount(user.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    private void showNotificationsPanel() {
        // Simple alert for now, can be improved to a real side panel
        try {
            User user = SessionManager.getInstance().getCurrentUser();
            if (user != null) {
                List<NotificationDAO.NotificationInfo> notes = notificationDAO.getRecentNotifications(user.getId(), 10);
                StringBuilder sb = new StringBuilder("Recent Notifications:\n\n");
                for (NotificationDAO.NotificationInfo n : notes) {
                    sb.append("• ").append(n.title).append(": ").append(n.message).append("\n");
                }

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Notifications");
                alert.setHeaderText(null);
                alert.setContentText(sb.toString());
                alert.showAndWait();

                notificationDAO.markAllAsRead(user.getId());
                refreshDashboard(); // Refresh to update badge
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showAddIncomeDialog() {
        // In a real app, this would open a dialog to add a negative expense or income
        // record
    }

    private void showCreateGroupDialog() {
        // Implement group creation logic
    }

    private List<CategoryBudget> getCategoryBudgets() {
        List<CategoryBudget> list = new ArrayList<>();
        try {
            User user = SessionManager.getInstance().getCurrentUser();
            if (user != null) {
                List<BudgetDAO.BudgetInfo> budgets = budgetDAO.getBudgetsWithSpending(user.getId());
                for (BudgetDAO.BudgetInfo b : budgets) {
                    list.add(new CategoryBudget(b.categoryName, b.spent, b.limit));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private List<Notification> getNotifications() {
        return new ArrayList<>();
    }

    public static class CategoryBudget {
        private String name;
        private double spent;
        private double limit;

        public CategoryBudget(String name, double spent, double limit) {
            this.name = name;
            this.spent = spent;
            this.limit = limit;
        }

        public String getCategoryName() {
            return name;
        }

        public double getSpent() {
            return spent;
        }

        public double getLimit() {
            return limit;
        }
    }

    public static class Notification {
        private String title;
        private String message;

        public Notification(String title, String message) {
            this.title = title;
            this.message = message;
        }
    }

    private LocalDate[] getDateRange(String filter) {
        LocalDate end = LocalDate.now();
        LocalDate start = switch (filter) {
            case "Last 7 Days" -> end.minusDays(7);
            case "Last 30 Days" -> end.minusDays(30);
            case "Last 3 Months" -> end.minusMonths(3);
            case "Last 6 Months" -> end.minusMonths(6);
            case "Last Year" -> end.minusYears(1);
            case "This Month" -> end.withDayOfMonth(1);
            case "Last Month" -> end.minusMonths(1).withDayOfMonth(1);
            case "This Year" -> end.withDayOfYear(1);
            default -> end.minusDays(30);
        };
        return new LocalDate[] { start, end };
    }

    private Canvas createSparklineChart(double width, double height, String colorHex) {
        Canvas canvas = new Canvas(width, height);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, width, height);
        Color color = Color.web(colorHex);

        double[] dataPoints = new double[15];
        Random rand = new Random();
        for (int i = 0; i < dataPoints.length; i++) {
            if (i == 0)
                dataPoints[i] = height / 2;
            else
                dataPoints[i] = Math.max(5, Math.min(height - 5, dataPoints[i - 1] + (rand.nextDouble() - 0.5) * 15));
        }

        gc.setStroke(color);
        gc.setLineWidth(2.5);
        gc.beginPath();
        double xStep = width / (dataPoints.length - 1);
        gc.moveTo(0, height - dataPoints[0]);
        for (int i = 1; i < dataPoints.length; i++)
            gc.lineTo(i * xStep, height - dataPoints[i]);
        gc.stroke();

        gc.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.color(color.getRed(), color.getGreen(), color.getBlue(), 0.2)),
                new Stop(1, Color.TRANSPARENT)));
        gc.beginPath();
        gc.moveTo(0, height);
        gc.lineTo(0, height - dataPoints[0]);
        for (int i = 1; i < dataPoints.length; i++)
            gc.lineTo(i * xStep, height - dataPoints[i]);
        gc.lineTo(width, height);
        gc.closePath();
        gc.fill();
        return canvas;
    }

    // Old date filter removed in favor of Advanced Filter Bar

    @FXML
    private void handleAddExpense() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AddExpenseDialog.fxml"));
            Parent root = loader.load();
            AddExpenseController controller = loader.getController();
            Stage dialog = new Stage();
            dialog.setTitle("Add Expense");
            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            dialog.setScene(scene);
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.showAndWait();
            if (controller.wasExpenseAdded())
                refreshDashboard();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static class DashboardData {
        List<CategorySpending> categoryData;
        Map<LocalDate, Double> dailyData;
        List<Expense> topExpenses;
        User user;
    }
}
