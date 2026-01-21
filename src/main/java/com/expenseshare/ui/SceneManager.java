package com.expenseshare.ui;

import com.expenseshare.ExpenseSplitterFX;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class SceneManager {
    private static SceneManager instance;
    private Stage primaryStage;
    private final Map<String, Parent> viewCache = new HashMap<>();

    public static final String VIEW_LOGIN = "/fxml/LoginView.fxml";
    public static final String VIEW_REGISTER = "/fxml/RegisterView.fxml";
    public static final String VIEW_DASHBOARD = "/fxml/DashboardView.fxml";
    public static final String VIEW_GROUPS = "/fxml/GroupsView.fxml";
    public static final String VIEW_GROUP_DETAIL = "/fxml/GroupDetailView.fxml";

    private SceneManager() {
    }

    public static SceneManager getInstance() {
        if (instance == null) {
            instance = new SceneManager();
        }
        return instance;
    }

    public void setPrimaryStage(Stage stage) {
        this.primaryStage = stage;
    }

    public void switchView(String fxmlPath) {
        try {
            Parent root = loadView(fxmlPath);

            // Fade out current scene if exists
            if (primaryStage.getScene() != null) {
                // For now, simpler exact switch. Animations can be enhanced.
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

                // Fade In
                root.setOpacity(0);
                primaryStage.setScene(scene);

                FadeTransition fade = new FadeTransition(Duration.millis(300), root);
                fade.setFromValue(0);
                fade.setToValue(1);
                fade.play();
            } else {
                // First scene
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
                primaryStage.setScene(scene);
                primaryStage.show();
            }

        } catch (Exception e) {
            System.err.println("CRITICAL ERROR: Failed to load view: " + fxmlPath);
            e.printStackTrace();
            Throwable cause = e.getCause();
            if (cause != null) {
                System.err.println("ROOT CAUSE:");
                cause.printStackTrace();
            }
            // Show alert or toast if possible
            Platform.runLater(() -> showToast("Error loading view: " + e.getMessage()));
        }
    }

    private Parent loadView(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(ExpenseSplitterFX.class.getResource(fxmlPath));
        return loader.load();
    }

    public void showToast(String message) {
        if (primaryStage == null || primaryStage.getScene() == null)
            return;

        Parent root = primaryStage.getScene().getRoot();
        if (root instanceof javafx.scene.layout.Pane) {
            javafx.scene.layout.Pane rootPane = (javafx.scene.layout.Pane) root;

            javafx.scene.control.Label toast = new javafx.scene.control.Label(message);
            toast.setStyle(
                    "-fx-background-color: #333; -fx-text-fill: white; -fx-padding: 10 20; -fx-background-radius: 20; -fx-font-size: 14px; -fx-opacity: 0.9;");

            // Position at bottom center
            // Since we can't easily rely on StackPane, we might need to assume or check
            // layout.
            // If BorderPane, we can't just adding to children on specific pos easily.
            // Better: Create a Popup or Stage, or enforce Root is StackPane.
            // For now, simpler: Use a transparent Stage overlay.

            final Stage toastStage = new Stage();
            toastStage.initOwner(primaryStage);
            toastStage.setResizable(false);
            toastStage.initStyle(javafx.stage.StageStyle.TRANSPARENT);

            javafx.scene.Scene scene = new javafx.scene.Scene(new javafx.scene.layout.StackPane(toast));
            scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
            toastStage.setScene(scene);

            // Center on parent
            toastStage.setOnShown(e -> {
                toastStage.setX(primaryStage.getX() + (primaryStage.getWidth() / 2) - (toast.getWidth() / 2));
                toastStage.setY(primaryStage.getY() + primaryStage.getHeight() - 100);
            });

            toastStage.show();

            // Animation
            FadeTransition fadeIn = new FadeTransition(Duration.millis(500), toast);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);

            FadeTransition fadeOut = new FadeTransition(Duration.millis(500), toast);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setDelay(Duration.seconds(2));
            fadeOut.setOnFinished(e -> toastStage.close());

            javafx.animation.SequentialTransition seq = new javafx.animation.SequentialTransition(fadeIn, fadeOut);
            seq.play();
        }
    }
}
