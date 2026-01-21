package com.expenseshare.ui.components;

import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class AvatarView extends StackPane {

    private final Circle background;
    private final Label initialsLabel;
    private final ImageView imageView;
    private static final double DEFAULT_SIZE = 40.0;

    public AvatarView() {
        this("", DEFAULT_SIZE);
    }

    public AvatarView(String username, double size) {
        setPrefSize(size, size);
        setMaxSize(size, size);

        background = new Circle(size / 2);
        background.getStyleClass().add("avatar");
        background.setFill(Color.web("#26a69a")); // fallback or use CSS

        initialsLabel = new Label();
        initialsLabel.getStyleClass().add("avatar-text");

        imageView = new ImageView();
        imageView.setFitWidth(size);
        imageView.setFitHeight(size);
        imageView.setPreserveRatio(true);

        // Clip image to circle
        Circle clip = new Circle(size / 2, size / 2, size / 2);
        imageView.setClip(clip);

        getChildren().addAll(background, initialsLabel);

        setUsername(username);
    }

    public void setUsername(String username) {
        if (username != null && !username.isEmpty()) {
            String initials = username.substring(0, 1).toUpperCase();
            if (username.contains(" ")) {
                try {
                    initials += username.split(" ")[1].substring(0, 1).toUpperCase();
                } catch (Exception ignored) {
                }
            } else if (username.length() > 1) {
                initials += username.substring(1, 2).toLowerCase();
            }
            initialsLabel.setText(initials);
        } else {
            initialsLabel.setText("?");
        }
    }

    public void setImage(Image image) {
        if (image != null) {
            imageView.setImage(image);
            if (!getChildren().contains(imageView)) {
                getChildren().add(imageView);
            }
            initialsLabel.setVisible(false);
            background.setVisible(false);
        } else {
            getChildren().remove(imageView);
            initialsLabel.setVisible(true);
            background.setVisible(true);
        }
    }
}
