package com.expenseshare.ui.components;

import com.expenseshare.model.Expense;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

public class ExpenseListCell extends ListCell<Expense> {

    private HBox content;
    private Label descriptionLabel;
    private Label dateLabel;
    private Label amountLabel;
    private Label payerLabel;
    private FontIcon categoryIcon;
    private AvatarView avatarView; // Custom component

    public ExpenseListCell() {
        super();

        descriptionLabel = new Label();
        descriptionLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: -fx-color-text-header;");

        dateLabel = new Label();
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: -fx-color-text-muted;");

        amountLabel = new Label();
        amountLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        payerLabel = new Label();
        payerLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: -fx-color-text-muted;");

        categoryIcon = new FontIcon("fas-shopping-bag");
        categoryIcon.setIconSize(16);
        categoryIcon.setIconColor(javafx.scene.paint.Color.web("#78909c"));

        avatarView = new AvatarView();

        VBox textContainer = new VBox(2);
        textContainer.getChildren().addAll(descriptionLabel, dateLabel);

        VBox amountContainer = new VBox(2);
        amountContainer.setAlignment(Pos.CENTER_RIGHT);
        amountContainer.getChildren().addAll(amountLabel, payerLabel);

        content = new HBox(10);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(10));
        content.getStyleClass().add("card");
        content.setStyle(
                "-fx-background-color: white; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.05), 5, 0, 0, 2);");

        HBox.setHgrow(textContainer, Priority.ALWAYS);

        content.getChildren().addAll(avatarView, textContainer, amountContainer);
    }

    @Override
    protected void updateItem(Expense item, boolean empty) {
        super.updateItem(item, empty);

        if (empty || item == null) {
            setGraphic(null);
            setText(null);
        } else {
            descriptionLabel.setText(item.getTitle());
            dateLabel.setText(item.getExpenseDate() != null ? item.getExpenseDate().toString() : "");
            amountLabel.setText(String.format("%s %.2f", item.getCurrency(), item.getAmount()));
            // payerLabel.setText("Paid by " + item.getPaidBy()); // Need user mapping

            // Logic for Amount Color
            // If "You Borrowed", Red. If "You Lent", Green.
            // Simplified:
            amountLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -fx-color-text-header;");

            avatarView.setUsername("User " + item.getPaidBy()); // Placeholder

            setGraphic(content);
        }
    }
}
