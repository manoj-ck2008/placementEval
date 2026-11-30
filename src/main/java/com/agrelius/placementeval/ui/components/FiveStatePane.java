package com.agrelius.placementeval.ui.components;

import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;

/**
 * Five-state view container supporting Loading-Skeleton, Empty, Populated, Error, and Offline
 * transitions driven by RK4 spring opacity and subtle vertical entrance motion.
 */
public class FiveStatePane extends StackPane {

    public enum ViewState {
        LOADING_SKELETON,
        EMPTY,
        POPULATED,
        ERROR,
        OFFLINE
    }

    private final ObjectProperty<ViewState> state = new SimpleObjectProperty<>(ViewState.EMPTY);
    private final SpringPhysicsEngine engine = new SpringPhysicsEngine();
    private final SpringPhysicsEngine.SpringChannel revealChannel;

    private Node activeNode;
    private ViewState previousState;
    private Runnable primaryAction;

    public FiveStatePane() {
        this.revealChannel = engine.createChannel(1.0, SpringPhysicsEngine.SPRING_SNAPPY, value -> {
            if (activeNode != null) {
                double clamped = Math.max(0.0, Math.min(1.0, value));
                activeNode.setOpacity(clamped);
                activeNode.setTranslateY((1.0 - clamped) * 8.0);
            }
        });
    }

    public ViewState getState() {
        return state.get();
    }

    public ObjectProperty<ViewState> stateProperty() {
        return state;
    }

    public Node activeStateNode() {
        return activeNode;
    }

    public void setReducedMotion(boolean reducedMotion) {
        engine.setReducedMotion(reducedMotion);
    }

    public void showPopulated(Node content) {
        this.primaryAction = null;
        state.set(ViewState.POPULATED);
        swapActiveNode(content != null ? content : new StackPane());
    }

    public void showLoading(String title, int skeletonRows) {
        this.primaryAction = null;
        state.set(ViewState.LOADING_SKELETON);

        VBox wrapper = new VBox(14);
        wrapper.setAlignment(Pos.TOP_LEFT);
        wrapper.setPadding(new Insets(24));
        wrapper.getStyleClass().add("obsidian-card");

        Label header = new Label(title == null || title.isBlank() ? "Loading Workspace" : title);
        header.setFont(FontRegistry.display(19.0, FontWeight.SEMI_BOLD));
        header.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        wrapper.getChildren().add(header);

        double barRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 8.0);
        String radiusCss = String.format("%.1fpx", Math.max(4.0, barRadius));
        int rows = Math.max(1, Math.min(8, skeletonRows));

        for (int i = 0; i < rows; i++) {
            Region bar = new Region();
            bar.setPrefHeight(i == 0 ? 22.0 : 44.0);
            bar.setMaxWidth(i % 2 == 0 ? Double.MAX_VALUE : 480.0);
            bar.setStyle("-fx-background-color: #1D1C24;"
                    + "-fx-border-color: rgba(217, 138, 78, 0.14);"
                    + "-fx-border-radius: " + radiusCss + ";"
                    + "-fx-background-radius: " + radiusCss + ";");
            wrapper.getChildren().add(bar);
        }
        swapActiveNode(wrapper);
    }

    public void showEmpty(
            VectorIcons.IconId iconId,
            String title,
            String description,
            String actionLabel,
            Runnable action) {
        this.primaryAction = action;
        state.set(ViewState.EMPTY);
        swapActiveNode(buildStatusCard(
                iconId != null ? iconId : VectorIcons.IconId.INFO,
                ObsidianCopperTokens.COPPER_PRIMARY,
                title,
                description,
                actionLabel,
                action,
                TactileCopperButton.Variant.PRIMARY_COPPER));
    }

    public void showError(String title, String message, Runnable onRetry) {
        this.primaryAction = onRetry;
        state.set(ViewState.ERROR);
        swapActiveNode(buildStatusCard(
                VectorIcons.IconId.ALERT,
                ObsidianCopperTokens.CRIMSON_ALERT,
                title,
                message,
                onRetry != null ? "Retry" : null,
                onRetry,
                TactileCopperButton.Variant.DANGER));
    }

    public void showOffline(String title, String message, Runnable onRetry) {
        this.primaryAction = onRetry;
        state.set(ViewState.OFFLINE);
        swapActiveNode(buildStatusCard(
                VectorIcons.IconId.WARN,
                ObsidianCopperTokens.AMBER_WARN,
                title,
                message,
                onRetry != null ? "Reconnect" : null,
                onRetry,
                TactileCopperButton.Variant.SECONDARY_GLASS));
    }

    public void triggerPrimaryAction() {
        if (primaryAction != null) {
            primaryAction.run();
        }
    }

    public void stepPhysics(double dtSeconds) {
        engine.step(dtSeconds);
    }

    public void dispose() {
        engine.stop();
    }

    private void swapActiveNode(Node next) {
        this.activeNode = next;
        getChildren().setAll(next);
        ViewState currentState = state.get();
        boolean stayFullOpacity = engine.isReducedMotion()
                || (currentState == ViewState.POPULATED && (previousState == null || previousState == ViewState.POPULATED));
        this.previousState = currentState;

        if (stayFullOpacity) {
            revealChannel.snapTo(1.0);
            next.setOpacity(1.0);
            next.setTranslateY(0.0);
        } else {
            revealChannel.snapTo(0.94);
            revealChannel.setTarget(1.0);
            engine.start();
        }
    }

    private Node buildStatusCard(
            VectorIcons.IconId iconId,
            String accentHex,
            String title,
            String description,
            String actionLabel,
            Runnable action,
            TactileCopperButton.Variant buttonVariant) {
        VBox card = new VBox(12);
        card.setAlignment(Pos.CENTER);
        card.setMaxWidth(520.0);
        card.setPadding(new Insets(28));
        card.getStyleClass().add("obsidian-card");

        double badgeRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 6.0);
        StackPane iconBadge = new StackPane(VectorIcons.icon(iconId, 26.0, accentHex));
        iconBadge.setMinSize(52, 52);
        iconBadge.setPrefSize(52, 52);
        iconBadge.setMaxSize(52, 52);
        iconBadge.setStyle("-fx-background-color: #1D1C24;"
                + "-fx-background-radius: " + String.format("%.1fpx", badgeRadius) + ";"
                + "-fx-border-color: " + accentHex + ";"
                + "-fx-border-radius: " + String.format("%.1fpx", badgeRadius) + ";"
                + "-fx-border-width: 1px;");

        Label titleLbl = new Label(title != null ? title : "");
        titleLbl.setFont(FontRegistry.display(20.0, FontWeight.BOLD));
        titleLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        titleLbl.setWrapText(true);

        Label descLbl = new Label(description != null ? description : "");
        descLbl.setFont(FontRegistry.ui(13.0, FontWeight.NORMAL));
        descLbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        descLbl.setWrapText(true);

        card.getChildren().addAll(iconBadge, titleLbl, descLbl);

        if (action != null && actionLabel != null && !actionLabel.isBlank()) {
            TactileCopperButton btn = new TactileCopperButton(actionLabel, null, buttonVariant);
            btn.setOnAction(e -> action.run());
            HBox actions = new HBox(btn);
            actions.setAlignment(Pos.CENTER);
            actions.setPadding(new Insets(6, 0, 0, 0));
            card.getChildren().add(actions);
        }

        StackPane centered = new StackPane(card);
        centered.setAlignment(Pos.CENTER);
        centered.setPadding(new Insets(24));
        return centered;
    }
}
