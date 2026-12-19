package com.agrelius.placementeval.ui.components;

import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Obsidian Copper toast notification banner with RK4 spring entrance and dismiss transitions.
 */
public class ToastBanner extends StackPane {

    public enum Tone {
        INFO_COPPER(ObsidianCopperTokens.COPPER_PRIMARY, VectorIcons.IconId.INFO),
        SUCCESS_EMERALD(ObsidianCopperTokens.EMERALD_SAFE, VectorIcons.IconId.CHECK),
        WARNING_AMBER(ObsidianCopperTokens.AMBER_WARN, VectorIcons.IconId.WARN),
        ERROR_CRIMSON(ObsidianCopperTokens.CRIMSON_ALERT, VectorIcons.IconId.ALERT);

        private final String hexColor;
        private final VectorIcons.IconId iconId;

        Tone(String hexColor, VectorIcons.IconId iconId) {
            this.hexColor = hexColor;
            this.iconId = iconId;
        }

        public String hexColor() {
            return hexColor;
        }

        public VectorIcons.IconId iconId() {
            return iconId;
        }
    }

    private final SpringPhysicsEngine engine = new SpringPhysicsEngine();
    private final SpringPhysicsEngine.SpringChannel visibilityChannel;
    private final HBox card = new HBox(12);
    private final StackPane iconSlot = new StackPane();
    private final Label titleLabel = new Label();
    private final Label detailLabel = new Label();

    private Tone currentTone = Tone.INFO_COPPER;
    private boolean showing = false;

    public ToastBanner() {
        setVisible(false);
        setManaged(false);
        setMaxWidth(440.0);
        setMaxHeight(Region.USE_PREF_SIZE);
        setPrefHeight(Region.USE_COMPUTED_SIZE);
        setPickOnBounds(false);

        double radius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 2.0);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setStyle("-fx-background-color: #1D1C24;"
                + "-fx-background-radius: " + String.format("%.1fpx", radius) + ";"
                + "-fx-border-color: rgba(217, 138, 78, 0.45);"
                + "-fx-border-radius: " + String.format("%.1fpx", radius) + ";"
                + "-fx-border-width: 1px;");

        titleLabel.setFont(FontRegistry.ui(13.0, FontWeight.BOLD));
        titleLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        detailLabel.setFont(FontRegistry.ui(12.0, FontWeight.NORMAL));
        detailLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        detailLabel.setWrapText(true);

        VBox textBox = new VBox(2, titleLabel, detailLabel);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.setGraphic(VectorIcons.icon(VectorIcons.IconId.CLOSE, 14.0, ObsidianCopperTokens.TEXT_STONE));
        closeBtn.getStyleClass().add("ghost-button");
        closeBtn.setPadding(new Insets(4));
        closeBtn.setOnAction(e -> dismiss());

        card.getChildren().addAll(iconSlot, textBox, closeBtn);
        getChildren().add(card);

        engine.setAutoStopWhenSettled(true);
        this.visibilityChannel = engine.createChannel(0.0, SpringPhysicsEngine.SPRING_BOUNCY, value -> {
            double clamped = Math.max(0.0, Math.min(1.0, value));
            setOpacity(clamped);
            setTranslateY((1.0 - clamped) * -14.0);
            if (!showing && clamped <= 0.01) {
                setVisible(false);
                setManaged(false);
            }
        });
    }

    public void show(Tone tone, String title, String detail) {
        this.currentTone = tone == null ? Tone.INFO_COPPER : tone;
        this.showing = true;

        titleLabel.setText(title == null ? "" : title);
        detailLabel.setText(detail == null ? "" : detail);
        iconSlot.getChildren().setAll(VectorIcons.icon(currentTone.iconId(), 18.0, currentTone.hexColor()));

        double radius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 2.0);
        String radiusCss = String.format("%.1fpx", radius);
        card.setStyle("-fx-background-color: #1D1C24;"
                + "-fx-background-radius: " + radiusCss + ";"
                + "-fx-border-color: " + currentTone.hexColor() + ";"
                + "-fx-border-radius: " + radiusCss + ";"
                + "-fx-border-width: 1px;");

        setVisible(true);
        setManaged(true);
        visibilityChannel.setConfig(SpringPhysicsEngine.SPRING_BOUNCY);
        visibilityChannel.setTarget(1.0);
        engine.start();
    }

    public void dismiss() {
        this.showing = false;
        visibilityChannel.setConfig(SpringPhysicsEngine.SPRING_SNAPPY);
        visibilityChannel.setTarget(0.0);
        if (engine.isReducedMotion()) {
            setVisible(false);
            setManaged(false);
        } else {
            engine.start();
        }
    }

    public boolean isShowing() {
        return showing;
    }

    public Tone currentTone() {
        return currentTone;
    }

    public String titleText() {
        return titleLabel.getText();
    }

    public void setReducedMotion(boolean reducedMotion) {
        engine.setReducedMotion(reducedMotion);
    }

    public void stepPhysics(double dtSeconds) {
        engine.step(dtSeconds);
    }

    public void dispose() {
        engine.stop();
    }
}
