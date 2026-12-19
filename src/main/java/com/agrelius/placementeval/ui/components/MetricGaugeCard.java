package com.agrelius.placementeval.ui.components;

import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * KPI and Placement Readiness Index gauge card with tabular JetBrains Mono readouts and
 * RK4 spring-animated progress fill.
 */
public class MetricGaugeCard extends VBox {

    public enum Tone {
        COPPER(ObsidianCopperTokens.COPPER_PRIMARY, ObsidianCopperTokens.COPPER_HIGHLIGHT),
        EMERALD(ObsidianCopperTokens.EMERALD_SAFE, ObsidianCopperTokens.EMERALD_SAFE),
        AMBER(ObsidianCopperTokens.AMBER_WARN, ObsidianCopperTokens.AMBER_WARN),
        CRIMSON(ObsidianCopperTokens.CRIMSON_ALERT, ObsidianCopperTokens.CRIMSON_ALERT);

        private final String barHex;
        private final String textHex;

        Tone(String barHex, String textHex) {
            this.barHex = barHex;
            this.textHex = textHex;
        }

        public String barHex() {
            return barHex;
        }

        public String textHex() {
            return textHex;
        }
    }

    private final SpringPhysicsEngine engine = new SpringPhysicsEngine();
    private final SpringPhysicsEngine.SpringChannel fillChannel;
    private final Label titleLabel = new Label();
    private final Label valueLabel = new Label("0.0");
    private final Label subtitleLabel = new Label();
    private final Region fillBar = new Region();
    private final StackPane trackPane = new StackPane();

    private String unitSuffix = "";
    private Tone currentTone = Tone.COPPER;

    public MetricGaugeCard(String title, VectorIcons.IconId iconId) {
        super(10);
        getStyleClass().add("obsidian-card");
        setPadding(new Insets(16));

        titleLabel.setText(title == null ? "" : title);
        titleLabel.setFont(FontRegistry.ui(12.5, FontWeight.SEMI_BOLD));
        titleLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        titleLabel.setWrapText(true);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        if (iconId != null) {
            header.getChildren().add(VectorIcons.icon(iconId, 16.0, ObsidianCopperTokens.COPPER_PRIMARY));
        }
        header.getChildren().add(titleLabel);

        valueLabel.setFont(FontRegistry.mono(26.0, FontWeight.BOLD));
        valueLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        subtitleLabel.setFont(FontRegistry.ui(12.0, FontWeight.NORMAL));
        subtitleLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        subtitleLabel.setWrapText(true);

        double trackRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 12.0);
        String trackRadiusCss = String.format("%.1fpx", Math.max(3.0, trackRadius));

        trackPane.setAlignment(Pos.CENTER_LEFT);
        trackPane.setPrefHeight(7.0);
        trackPane.setMinHeight(7.0);
        trackPane.setMaxHeight(7.0);
        trackPane.setStyle("-fx-background-color: #0D0D12; -fx-background-radius: " + trackRadiusCss
                + "; -fx-border-color: rgba(244, 239, 230, 0.08); -fx-border-radius: " + trackRadiusCss + ";");

        fillBar.setPrefHeight(7.0);
        fillBar.setMinHeight(7.0);
        fillBar.setMaxHeight(7.0);
        fillBar.setMaxWidth(0.0);
        fillBar.setStyle("-fx-background-color: " + currentTone.barHex() + "; -fx-background-radius: " + trackRadiusCss + ";");
        trackPane.getChildren().add(fillBar);

        getChildren().addAll(header, valueLabel, trackPane, subtitleLabel);

        engine.setAutoStopWhenSettled(true);
        this.fillChannel = engine.createChannel(0.0, SpringPhysicsEngine.SPRING_GENTLE, ratio -> updateFillWidth(ratio));
        trackPane.widthProperty().addListener((obs, oldV, newV) -> updateFillWidth(fillChannel.position()));
    }

    public void setMetric(double value, double maxValue, String unitSuffix, String subtitle, Tone tone) {
        setMetric(value, maxValue, "%.1f", unitSuffix, subtitle, tone);
    }

    public void setIntegerMetric(int value, int maxValue, String unitSuffix, String subtitle, Tone tone) {
        setMetric(value, maxValue, "%.0f", unitSuffix, subtitle, tone);
    }

    public void setMetric(
            double value,
            double maxValue,
            String formatPattern,
            String unitSuffix,
            String subtitle,
            Tone tone
    ) {
        double safeMax = maxValue <= 0.0 ? 100.0 : maxValue;
        double safeVal = Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
        double ratio = Math.max(0.0, Math.min(1.0, safeVal / safeMax));
        String fmt = (formatPattern == null || formatPattern.isBlank()) ? "%.1f" : formatPattern;

        this.unitSuffix = unitSuffix == null ? "" : unitSuffix;
        this.currentTone = tone == null ? Tone.COPPER : tone;

        valueLabel.setText(String.format(fmt + "%s", safeVal, this.unitSuffix));
        valueLabel.setTextFill(ObsidianCopperTokens.color(this.currentTone.textHex()));
        subtitleLabel.setText(subtitle == null ? "" : subtitle);

        double trackRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 12.0);
        String trackRadiusCss = String.format("%.1fpx", Math.max(3.0, trackRadius));
        fillBar.setStyle("-fx-background-color: " + this.currentTone.barHex() + "; -fx-background-radius: " + trackRadiusCss + ";");

        fillChannel.setTarget(ratio);
        engine.start();
    }

    public double animatedRatio() {
        return fillChannel.position();
    }

    public String formattedValue() {
        return valueLabel.getText();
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

    private void updateFillWidth(double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        double trackW = trackPane.getWidth();
        if (trackW > 0.0) {
            double targetW = trackW * clamped;
            fillBar.setPrefWidth(targetW);
            fillBar.setMaxWidth(targetW);
        }
    }
}
