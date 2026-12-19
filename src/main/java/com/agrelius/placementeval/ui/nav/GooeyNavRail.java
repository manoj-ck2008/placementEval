package com.agrelius.placementeval.ui.nav;

import com.agrelius.placementeval.ui.physics.GooeyCapsuleModel;
import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.FontWeight;

/**
 * Viscous copper-glass vertical navigation rail built on RefractiveGlassPane,
 * GooeyCapsuleModel, SpringPhysicsEngine, ConcentricRadius, and VectorIcons.
 */
public class GooeyNavRail extends RefractiveGlassPane {

    public interface DestinationListener {
        void onDestinationSelected(NavDestination destination);
    }

    private static final double RAIL_WIDTH = 244.0;
    private static final double ITEM_HEIGHT = 42.0;
    private static final double ITEM_SPACING = 6.0;
    private static final double CAPSULE_RADIUS = 21.0;

    private final GooeyMetaballLayer metaballLayer = new GooeyMetaballLayer();
    private final GooeyCapsuleModel capsuleModel;
    private final VBox container = new VBox(12);
    private final VBox itemsBox = new VBox(ITEM_SPACING);
    private final Label modeBadge = new Label("CANDIDATE");
    private final Map<NavDestination, HBox> itemNodes = new HashMap<>();
    private final ObjectProperty<NavDestination> selectedDestination = new SimpleObjectProperty<>();

    private List<NavDestination> activeDestinations = new ArrayList<>();
    private NavDestination hoveredDestination;
    private DestinationListener onDestinationSelected;
    private boolean evaluatorMode;

    private AnimationTimer physicsTimer;
    private long lastNanos = -1L;

    public GooeyNavRail(boolean evaluatorMode) {
        this(null, evaluatorMode);
    }

    public GooeyNavRail(AmbientObsidianBackdrop backdrop, boolean evaluatorMode) {
        super(backdrop, ObsidianCopperTokens.RADIUS_SHELL);
        this.evaluatorMode = evaluatorMode;
        this.capsuleModel = new GooeyCapsuleModel(
                slotCenterY(0),
                RAIL_WIDTH * 0.5,
                CAPSULE_RADIUS,
                1.0,
                GooeyCapsuleModel.Axis.VERTICAL);

        setMinWidth(RAIL_WIDTH);
        setPrefWidth(RAIL_WIDTH);
        setMaxWidth(RAIL_WIDTH);
        setPadding(new Insets(14));

        buildLayout();
        setEvaluatorMode(evaluatorMode);

        widthProperty().addListener((obs, oldV, newV) -> syncTargetToActiveItem(true));
        heightProperty().addListener((obs, oldV, newV) -> renderMetaball());
        itemsBox.layoutBoundsProperty().addListener((obs, oldV, newV) -> {
            if (capsuleModel.isSettled()) {
                syncTargetToActiveItem(true);
            } else {
                renderMetaball();
            }
        });
    }

    private void buildLayout() {
        Label brandTitle = new Label("Meridian");
        brandTitle.setFont(FontRegistry.display(22.0, FontWeight.BOLD));
        brandTitle.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        brandTitle.setMinWidth(Region.USE_PREF_SIZE);

        Label brandSub = new Label("PLACEMENT EVAL");
        brandSub.setFont(FontRegistry.mono(10.0, FontWeight.BOLD));
        brandSub.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_PRIMARY));
        brandSub.setMinWidth(Region.USE_PREF_SIZE);

        VBox brandBox = new VBox(2, brandTitle, brandSub);
        modeBadge.getStyleClass().add("badge-copper");
        modeBadge.setMinWidth(Region.USE_PREF_SIZE);

        HBox header = new HBox(8, brandBox, spacer(), modeBadge);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(4, 6, 8, 6));

        Region divider = new Region();
        divider.setMinHeight(1.0);
        divider.setPrefHeight(1.0);
        divider.setStyle("-fx-background-color: rgba(142, 83, 39, 0.35);");

        StackPane navStack = new StackPane(metaballLayer, itemsBox);
        navStack.setAlignment(Pos.TOP_LEFT);
        VBox.setVgrow(navStack, Priority.ALWAYS);

        container.getChildren().addAll(header, divider, navStack);
        setContent(container);
    }

    public boolean isEvaluatorMode() {
        return evaluatorMode;
    }

    public final void setEvaluatorMode(boolean evaluatorMode) {
        this.evaluatorMode = evaluatorMode;
        modeBadge.setText(evaluatorMode ? "EVALUATOR" : "CANDIDATE");
        setDestinations(NavDestination.forMode(evaluatorMode));
    }

    public void setDestinations(List<NavDestination> destinations) {
        this.activeDestinations = destinations == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(destinations));
        this.hoveredDestination = null;
        itemNodes.clear();
        itemsBox.getChildren().clear();

        double innerRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_SHELL, 14.0);
        String radiusCss = String.format("%.1fpx", Math.max(8.0, innerRadius));

        for (NavDestination dest : activeDestinations) {
            Node icon = VectorIcons.icon(dest.iconId(), 17.0, ObsidianCopperTokens.TEXT_STONE);
            Label text = new Label(dest.label());
            text.setFont(FontRegistry.ui(13.0, FontWeight.SEMI_BOLD));
            text.setTextFill(ObsidianCopperTokens.color("#B6AEA2"));
            text.setMinWidth(Region.USE_PREF_SIZE);

            HBox row = new HBox(12, icon, text);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setMinHeight(ITEM_HEIGHT);
            row.setPrefHeight(ITEM_HEIGHT);
            row.setPadding(new Insets(0, 14, 0, 16));
            row.setStyle("-fx-background-radius: " + radiusCss + "; -fx-cursor: hand;");

            row.setOnMouseEntered(e -> hoverDestination(dest));
            row.setOnMouseExited(e -> clearHover());
            row.setOnMouseClicked(e -> select(dest));

            itemNodes.put(dest, row);
            itemsBox.getChildren().add(row);
        }

        if (!activeDestinations.isEmpty()) {
            select(activeDestinations.get(0));
            capsuleModel.snapTo(slotCenterY(0));
        }
        renderMetaball();
    }

    public List<NavDestination> destinations() {
        return activeDestinations;
    }

    public NavDestination getSelectedDestination() {
        return selectedDestination.get();
    }

    public ObjectProperty<NavDestination> selectedDestinationProperty() {
        return selectedDestination;
    }

    public void select(NavDestination destination) {
        if (destination == null || !activeDestinations.contains(destination)) {
            return;
        }
        selectedDestination.set(destination);
        updateRowVisualStyles();
        syncTargetToActiveItem(false);
        if (onDestinationSelected != null) {
            onDestinationSelected.onDestinationSelected(destination);
        }
    }

    public void hoverDestination(NavDestination destination) {
        if (destination != null && activeDestinations.contains(destination)) {
            this.hoveredDestination = destination;
            syncTargetToActiveItem(false);
        }
    }

    public void clearHover() {
        this.hoveredDestination = null;
        syncTargetToActiveItem(false);
    }

    public void setOnDestinationSelected(DestinationListener listener) {
        this.onDestinationSelected = listener;
    }

    public GooeyCapsuleModel capsuleModel() {
        return capsuleModel;
    }

    public void stepPhysics(double dtSeconds) {
        capsuleModel.step(dtSeconds);
        renderMetaball();
    }

    @Override
    public void setReducedMotion(boolean reducedMotion) {
        super.setReducedMotion(reducedMotion);
        capsuleModel.setReducedMotion(reducedMotion);
        renderMetaball();
    }

    @Override
    public void start() {
        super.start();
        if (isReducedMotion() || !Platform.isFxApplicationThread()) {
            return;
        }
        if (physicsTimer == null) {
            physicsTimer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (lastNanos < 0L) {
                        lastNanos = now;
                        return;
                    }
                    double dt = Math.min(0.05, (now - lastNanos) * 1e-9);
                    lastNanos = now;
                    if (!capsuleModel.isSettled()) {
                        stepPhysics(dt);
                    }
                }
            };
        }
        lastNanos = -1L;
        physicsTimer.start();
    }

    @Override
    public void stop() {
        super.stop();
        lastNanos = -1L;
        if (physicsTimer != null && Platform.isFxApplicationThread()) {
            physicsTimer.stop();
        }
    }

    private void syncTargetToActiveItem(boolean snap) {
        NavDestination active = hoveredDestination != null ? hoveredDestination : selectedDestination.get();
        if (active == null) {
            return;
        }
        int idx = activeDestinations.indexOf(active);
        if (idx < 0) {
            return;
        }
        double targetY = resolveItemCenterY(active, idx);
        double crossX = Math.max(40.0, (getWidth() > 20.0 ? getWidth() - 28.0 : RAIL_WIDTH - 28.0) * 0.5);
        if (snap || isReducedMotion()) {
            capsuleModel.setTargetPosition(targetY, crossX);
            capsuleModel.snapTo(targetY);
            renderMetaball();
        } else {
            capsuleModel.setTargetPosition(targetY, crossX);
        }
    }

    private double resolveItemCenterY(NavDestination dest, int index) {
        HBox row = itemNodes.get(dest);
        if (!itemsBox.isNeedsLayout()
                && itemsBox.getHeight() > 1.0
                && row != null
                && row.getBoundsInParent().getHeight() > 1.0) {
            return row.getBoundsInParent().getCenterY();
        }
        return slotCenterY(index);
    }

    private static double slotCenterY(int index) {
        return index * (ITEM_HEIGHT + ITEM_SPACING) + ITEM_HEIGHT * 0.5;
    }

    private void updateRowVisualStyles() {
        NavDestination current = selectedDestination.get();
        double innerRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_SHELL, 14.0);
        String radiusCss = String.format("%.1fpx", Math.max(8.0, innerRadius));

        for (Map.Entry<NavDestination, HBox> entry : itemNodes.entrySet()) {
            boolean active = entry.getKey() == current;
            HBox row = entry.getValue();
            Color textColor = ObsidianCopperTokens.color(
                    active ? ObsidianCopperTokens.TEXT_IVORY : "#B6AEA2");
            Color iconColor = ObsidianCopperTokens.color(
                    active ? ObsidianCopperTokens.COPPER_HIGHLIGHT : ObsidianCopperTokens.TEXT_STONE);

            for (Node child : row.getChildren()) {
                if (child instanceof Label) {
                    Label lbl = (Label) child;
                    lbl.setTextFill(textColor);
                } else if (child instanceof javafx.scene.shape.SVGPath) {
                    javafx.scene.shape.SVGPath svg = (javafx.scene.shape.SVGPath) child;
                    svg.setFill(iconColor);
                }
            }

            row.setStyle("-fx-background-color: transparent;"
                    + "-fx-background-radius: " + radiusCss + ";"
                    + "-fx-cursor: hand;");
        }
    }

    private void renderMetaball() {
        double w = itemsBox.getWidth() > 2.0 ? itemsBox.getWidth() : RAIL_WIDTH - 28.0;
        double h = itemsBox.getHeight() > 2.0 ? itemsBox.getHeight()
                : Math.max(240.0, activeDestinations.size() * (ITEM_HEIGHT + ITEM_SPACING));
        double minorHalfSpan = Math.max(0.0, (w - 2.0 * CAPSULE_RADIUS) * 0.5);
        metaballLayer.renderPill(capsuleModel, w, h, 0.0, minorHalfSpan);
    }

    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
