package com.library.util;

import javafx.scene.Group;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

/**
 * Reusable JavaFX vector logo matching {@code /images/library-logo.svg}.
 * Uses crisp green-and-white vector shapes so it scales cleanly at any size.
 */
public final class LogoView {

    private LogoView() {
    }

    public static StackPane create(double size) {
        double scale = size / 64.0;

        Rectangle bg = new Rectangle(56, 56);
        bg.setArcWidth(28);
        bg.setArcHeight(28);
        bg.setFill(Color.web("#15803D"));

        SVGPath leftPage = new SVGPath();
        leftPage.setContent("M16 20 C22 18, 28 19, 31 23 L31 46 C28 43, 22 42, 16 44 Z");
        leftPage.setFill(Color.WHITE);

        SVGPath rightPage = new SVGPath();
        rightPage.setContent("M48 20 C42 18, 36 19, 33 23 L33 46 C36 43, 42 42, 48 44 Z");
        rightPage.setFill(Color.web("#DCFCE7"));

        SVGPath lines = new SVGPath();
        lines.setContent("M20 27 L27 28 M20 32 L27 33 M20 37 L27 38 M37 28 L44 27 M37 33 L44 32 M37 38 L44 37");
        lines.setStroke(Color.web("#15803D"));
        lines.setStrokeWidth(1.8);
        lines.setFill(Color.TRANSPARENT);

        Group artwork = new Group(bg, leftPage, rightPage, lines);
        bg.setX(4);
        bg.setY(4);
        artwork.setScaleX(scale);
        artwork.setScaleY(scale);

        StackPane container = new StackPane(artwork);
        container.setPrefSize(size, size);
        container.setMinSize(size, size);
        container.setMaxSize(size, size);
        return container;
    }
}
