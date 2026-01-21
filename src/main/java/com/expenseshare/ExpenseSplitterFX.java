package com.expenseshare;

import com.expenseshare.ui.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

public class ExpenseSplitterFX extends Application {

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Expense Splitter");
        primaryStage.setWidth(1000);
        primaryStage.setHeight(700);

        SceneManager.getInstance().setPrimaryStage(primaryStage);

        // Load initial view
        SceneManager.getInstance().switchView(SceneManager.VIEW_LOGIN);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
