package com.agrelius.placementeval.ui.arena;

import com.agrelius.placementeval.domain.TimerUrgencyState;
import com.agrelius.placementeval.ui.components.TactileCopperButton;
import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Refractive glass countdown header displaying tabular JetBrains Mono MM:SS readout,
 * spring-smoothed ProgressBar, and Emerald -> Amber -> Crimson urgency transitions.
 */
public class DynamicCountdownHeader extends RefractiveGlassPane {

    private final Label titleLabel = new Label("Assessment Blueprint");
    private final Label answeredLabel = new Label("0 / 0 Answered");
    private final Label autosaveLabel = new Label("Autosave Ready");
    private final Label timerLabel = new Label("00:00");
    private final Label urgencyBadge = new Label("On Track");
    private final ProgressBar progressBar = new ProgressBar(1.0);
    private final TactileCopperButton fastDemoButton =
            new TactileCopperButton("Fast-Demo Timer", VectorIcons.IconId.TIMER, TactileCopperButton.Variant.GHOST);

    private final SpringPhysicsEngine springEngine = new SpringPhysicsEngine();
    private final SpringPhysicsEngine.SpringChannel progressChannel;
    private final SpringPhysicsEngine.SpringChannel pulseChannel;

    private Runnable onFastDemoRequested;

    public DynamicCountdownHeader() {
        this(null);
    }

    public DynamicCountdownHeader(AmbientObsidianBackdrop backdrop) {
        super(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        setPadding(new Insets(14, 18, 14, 18));

        this.progressChannel = springEngine.createChannel(1.0, SpringPhysicsEngine.SPRING_SNAPPY,
                value -> progressBar.setProgress(Math.max(0.0, Math.min(1.0, value))));
        this.pulseChannel = springEngine.createChannel(1.0, SpringPhysicsEngine.SPRING_BOUNCY, value -> {
            timerLabel.setScaleX(value);
            timerLabel.setScaleY(value);
        });

        titleLabel.setFont(FontRegistry.display(18.0, FontWeight.BOLD));
        titleLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));

        answeredLabel.setFont(FontRegistry.mono(12.5, FontWeight.BOLD));
        answeredLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_HIGHLIGHT));

        autosaveLabel.setFont(FontRegistry.ui(11.5, FontWeight.SEMI_BOLD));
        autosaveLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));

        timerLabel.setFont(FontRegistry.mono(26.0, FontWeight.BOLD));
        timerLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.EMERALD_SAFE));

        urgencyBadge.getStyleClass().add("badge-emerald");

        fastDemoButton.setOnAction(e -> {
            if (onFastDemoRequested != null) {
                onFastDemoRequested.run();
            }
        });

        HBox timerReadoutBox = new HBox(10,
                VectorIcons.icon(VectorIcons.IconId.TIMER, 20.0, ObsidianCopperTokens.COPPER_HIGHLIGHT),
                timerLabel,
                urgencyBadge);
        timerReadoutBox.setAlignment(Pos.CENTER_RIGHT);

        double innerRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 6.0);
        timerReadoutBox.setPadding(new Insets(6, 12, 6, 12));
        timerReadoutBox.setStyle("-fx-background-color: rgba(14, 14, 18, 0.85);"
                + "-fx-background-radius: " + String.format("%.1fpx", innerRadius) + ";"
                + "-fx-border-color: rgba(217, 138, 78, 0.25);"
                + "-fx-border-radius: " + String.format("%.1fpx", innerRadius) + ";"
                + "-fx-border-width: 1px;");

        VBox leftMeta = new VBox(4, titleLabel, new HBox(14, answeredLabel, autosaveLabel));
        leftMeta.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topRow = new HBox(14, leftMeta, spacer, fastDemoButton, timerReadoutBox);
        topRow.setAlignment(Pos.CENTER_LEFT);

        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.getStyleClass().add(ObsidianCopperTokens.TIMER_NORMAL_CLASS);

        VBox layout = new VBox(10, topRow, progressBar);
        setContent(layout);
    }

    public void configureSession(String blueprintTitle, int totalSeconds, int totalQuestions) {
        Runnable task = () -> {
            titleLabel.setText(blueprintTitle != null ? blueprintTitle : "Assessment Blueprint");
            updateTimerInternal(totalSeconds, totalSeconds, TimerUrgencyState.fromRemainingSeconds(totalSeconds), 0, totalQuestions);
            progressChannel.snapTo(1.0);
            progressBar.setProgress(1.0);
        };
        runOnFxOrDirect(task);
    }

    public void updateTimer(
            int remainingSeconds,
            int totalSeconds,
            TimerUrgencyState urgency,
            int answeredCount,
            int totalQuestions
    ) {
        runOnFxOrDirect(() -> updateTimerInternal(remainingSeconds, totalSeconds, urgency, answeredCount, totalQuestions));
    }

    public void updateAnsweredCount(int answeredCount, int totalQuestions) {
        runOnFxOrDirect(() -> answeredLabel.setText(answeredCount + " / " + totalQuestions + " Answered"));
    }

    public void updateAutosaveStatus(String statusText) {
        runOnFxOrDirect(() -> autosaveLabel.setText(statusText != null ? statusText : "Autosave Ready"));
    }

    public void setOnFastDemoRequested(Runnable onFastDemoRequested) {
        this.onFastDemoRequested = onFastDemoRequested;
    }

    public String timerText() {
        return timerLabel.getText();
    }

    public String answeredText() {
        return answeredLabel.getText();
    }

    public List<String> progressBarStyleClasses() {
        return Collections.unmodifiableList(new ArrayList<>(progressBar.getStyleClass()));
    }

    @Override
    public void setReducedMotion(boolean reducedMotion) {
        super.setReducedMotion(reducedMotion);
        springEngine.setReducedMotion(reducedMotion);
    }

    @Override
    public void start() {
        super.start();
        springEngine.start();
    }

    @Override
    public void stop() {
        super.stop();
        springEngine.stop();
    }

    @Override
    public void dispose() {
        super.dispose();
        springEngine.stop();
        fastDemoButton.dispose();
    }

    private void updateTimerInternal(
            int remainingSeconds,
            int totalSeconds,
            TimerUrgencyState urgency,
            int answeredCount,
            int totalQuestions
    ) {
        int clampedSecs = Math.max(0, remainingSeconds);
        int mins = clampedSecs / 60;
        int secs = clampedSecs % 60;
        timerLabel.setText(String.format("%02d:%02d", mins, secs));
        answeredLabel.setText(answeredCount + " / " + totalQuestions + " Answered");

        double ratio = totalSeconds > 0 ? Math.max(0.0, Math.min(1.0, (double) clampedSecs / totalSeconds)) : 0.0;
        if (springEngine.isReducedMotion()) {
            progressChannel.snapTo(ratio);
            progressBar.setProgress(ratio);
        } else {
            progressChannel.setTarget(ratio);
            springEngine.start();
        }

        TimerUrgencyState effectiveUrgency = urgency != null
                ? urgency
                : TimerUrgencyState.fromRemainingSeconds(clampedSecs);

        progressBar.getStyleClass().removeAll(
                ObsidianCopperTokens.TIMER_NORMAL_CLASS,
                ObsidianCopperTokens.TIMER_WARNING_CLASS,
                ObsidianCopperTokens.TIMER_CRITICAL_CLASS
        );
        urgencyBadge.getStyleClass().removeAll("badge-emerald", "badge-amber", "badge-crimson");

        switch (effectiveUrgency) {
            case EMERALD:
                progressBar.getStyleClass().add(ObsidianCopperTokens.TIMER_NORMAL_CLASS);
                urgencyBadge.getStyleClass().add("badge-emerald");
                urgencyBadge.setText("On Track");
                timerLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.EMERALD_SAFE));
                break;
            case AMBER:
                progressBar.getStyleClass().add(ObsidianCopperTokens.TIMER_WARNING_CLASS);
                urgencyBadge.getStyleClass().add("badge-amber");
                urgencyBadge.setText("5m Warning");
                timerLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.AMBER_WARN));
                break;
            case CRIMSON:
                progressBar.getStyleClass().add(ObsidianCopperTokens.TIMER_CRITICAL_CLASS);
                urgencyBadge.getStyleClass().add("badge-crimson");
                urgencyBadge.setText("Critical");
                timerLabel.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.CRIMSON_ALERT));
                if (!springEngine.isReducedMotion()) {
                    pulseChannel.snapTo(1.05);
                    pulseChannel.setTarget(1.0);
                    springEngine.start();
                }
                break;
            default:
                break;
        }
    }

    private static void runOnFxOrDirect(Runnable task) {
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            try {
                Platform.runLater(task);
            } catch (IllegalStateException notStarted) {
                task.run();
            }
        }
    }
}
