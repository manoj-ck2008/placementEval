package com.agrelius.placementeval.ui.nav;

import com.agrelius.placementeval.ui.physics.GooeyCapsuleModel;
import com.agrelius.placementeval.ui.shader.AmbientObsidianBackdrop;
import com.agrelius.placementeval.ui.shader.RefractiveGlassPane;
import com.agrelius.placementeval.ui.theme.ConcentricRadius;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.text.FontWeight;

/**
 * Horizontal gooey copper-glass tab strip built on RefractiveGlassPane and GooeyCapsuleModel.
 */
public class GooeyTabStrip extends RefractiveGlassPane {

    public interface TabSelectionListener {
        void onTabSelected(String tabId);
    }

    public static final class TabSpec {
        private final String id;
        private final String label;
        private final VectorIcons.IconId iconId;

        public TabSpec(String id, String label, VectorIcons.IconId iconId) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Tab id must not be blank");
            }
            if (label == null || label.isBlank()) {
                throw new IllegalArgumentException("Tab label must not be blank");
            }
            this.id = id;
            this.label = label;
            this.iconId = iconId;
        }

        public String id() {
            return id;
        }

        public String label() {
            return label;
        }

        public VectorIcons.IconId iconId() {
            return iconId;
        }
    }

    private static final double TAB_WIDTH = 128.0;
    private static final double TAB_HEIGHT = 36.0;
    private static final double TAB_SPACING = 6.0;
    private static final double CAPSULE_RADIUS = 18.0;

    private final GooeyMetaballLayer metaballLayer = new GooeyMetaballLayer();
    private final GooeyCapsuleModel capsuleModel;
    private final HBox tabsBox = new HBox(TAB_SPACING);
    private final Map<String, HBox> tabNodes = new LinkedHashMap<>();
    private final StringProperty selectedTabId = new SimpleStringProperty();

    private List<TabSpec> tabs = new ArrayList<>();
    private String hoveredTabId;
    private TabSelectionListener onTabSelected;
    private AnimationTimer physicsTimer;
    private long lastNanos = -1L;

    public GooeyTabStrip(List<TabSpec> tabs) {
        this(null, tabs);
    }

    public GooeyTabStrip(AmbientObsidianBackdrop backdrop, List<TabSpec> tabs) {
        super(backdrop, ObsidianCopperTokens.RADIUS_CARD);
        this.capsuleModel = new GooeyCapsuleModel(
                slotCenterX(0),
                TAB_HEIGHT * 0.5,
                CAPSULE_RADIUS,
                1.0,
                GooeyCapsuleModel.Axis.HORIZONTAL);

        setPadding(new Insets(6));
        tabsBox.setAlignment(Pos.CENTER_LEFT);
        StackPane stack = new StackPane(metaballLayer, tabsBox);
        stack.setAlignment(Pos.CENTER_LEFT);
        setContent(stack);

        setTabs(tabs);
        widthProperty().addListener((obs, oldV, newV) -> renderMetaball());
        tabsBox.layoutBoundsProperty().addListener((obs, oldV, newV) -> {
            if (capsuleModel.isSettled()) {
                syncCapsuleTarget(true);
            } else {
                renderMetaball();
            }
        });
    }

    public final void setTabs(List<TabSpec> specs) {
        this.tabs = specs == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(specs));
        this.hoveredTabId = null;
        tabNodes.clear();
        tabsBox.getChildren().clear();

        double innerRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 6.0);
        String radiusCss = String.format("%.1fpx", Math.max(6.0, innerRadius));

        for (TabSpec spec : this.tabs) {
            HBox cell = new HBox(7);
            cell.setAlignment(Pos.CENTER);
            cell.setMinWidth(TAB_WIDTH);
            cell.setPrefHeight(TAB_HEIGHT);
            cell.setPadding(new Insets(0, 12, 0, 12));
            cell.setStyle("-fx-background-radius: " + radiusCss + "; -fx-cursor: hand;");

            if (spec.iconId() != null) {
                cell.getChildren().add(VectorIcons.icon(spec.iconId(), 15.0, ObsidianCopperTokens.TEXT_STONE));
            }
            Label label = new Label(spec.label());
            label.setMinWidth(Region.USE_PREF_SIZE);
            label.setFont(FontRegistry.ui(12.5, FontWeight.SEMI_BOLD));
            label.setTextFill(ObsidianCopperTokens.color("#B6AEA2"));
            cell.getChildren().add(label);

            cell.setOnMouseEntered(e -> hoverTab(spec.id()));
            cell.setOnMouseExited(e -> clearHover());
            cell.setOnMouseClicked(e -> selectTab(spec.id()));

            tabNodes.put(spec.id(), cell);
            tabsBox.getChildren().add(cell);
        }

        if (!this.tabs.isEmpty()) {
            selectTab(this.tabs.get(0).id());
            capsuleModel.snapTo(slotCenterX(0));
        }
        renderMetaball();
    }

    public String getSelectedTabId() {
        return selectedTabId.get();
    }

    public StringProperty selectedTabIdProperty() {
        return selectedTabId;
    }

    public void selectTab(String tabId) {
        if (tabId == null || !tabNodes.containsKey(tabId)) {
            return;
        }
        selectedTabId.set(tabId);
        updateTabStyles();
        syncCapsuleTarget(false);
        if (onTabSelected != null) {
            onTabSelected.onTabSelected(tabId);
        }
    }

    public void hoverTab(String tabId) {
        if (tabId != null && tabNodes.containsKey(tabId)) {
            this.hoveredTabId = tabId;
            syncCapsuleTarget(false);
        }
    }

    public void clearHover() {
        this.hoveredTabId = null;
        syncCapsuleTarget(false);
    }

    public void setOnTabSelected(TabSelectionListener onTabSelected) {
        this.onTabSelected = onTabSelected;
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

    private void syncCapsuleTarget(boolean snap) {
        String activeId = hoveredTabId != null ? hoveredTabId : selectedTabId.get();
        if (activeId == null) {
            return;
        }
        int idx = indexOfTab(activeId);
        if (idx < 0) {
            return;
        }
        double targetX = resolveTabCenterX(activeId, idx);
        double crossY = TAB_HEIGHT * 0.5;
        if (snap || isReducedMotion()) {
            capsuleModel.setTargetPosition(targetX, crossY);
            capsuleModel.snapTo(targetX);
            renderMetaball();
        } else {
            capsuleModel.setTargetPosition(targetX, crossY);
        }
    }

    private int indexOfTab(String id) {
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private double resolveTabCenterX(String id, int idx) {
        HBox cell = tabNodes.get(id);
        if (!tabsBox.isNeedsLayout()
                && tabsBox.getWidth() > 1.0
                && cell != null
                && cell.getBoundsInParent().getWidth() > 1.0) {
            return cell.getBoundsInParent().getCenterX();
        }
        return slotCenterX(idx);
    }

    private static double slotCenterX(int idx) {
        return idx * (TAB_WIDTH + TAB_SPACING) + TAB_WIDTH * 0.5;
    }

    private void updateTabStyles() {
        String current = selectedTabId.get();
        double innerRadius = ConcentricRadius.inner(ObsidianCopperTokens.RADIUS_CARD, 6.0);
        String radiusCss = String.format("%.1fpx", Math.max(6.0, innerRadius));

        for (Map.Entry<String, HBox> entry : tabNodes.entrySet()) {
            boolean active = entry.getKey().equals(current);
            HBox cell = entry.getValue();
            for (Node child : cell.getChildren()) {
                if (child instanceof Label) {
                    Label lbl = (Label) child;
                    lbl.setTextFill(ObsidianCopperTokens.color(
                            active ? ObsidianCopperTokens.TEXT_IVORY : "#B6AEA2"));
                } else if (child instanceof javafx.scene.shape.SVGPath) {
                    javafx.scene.shape.SVGPath svg = (javafx.scene.shape.SVGPath) child;
                    svg.setFill(ObsidianCopperTokens.color(
                            active ? ObsidianCopperTokens.COPPER_HIGHLIGHT : ObsidianCopperTokens.TEXT_STONE));
                }
            }
            cell.setStyle("-fx-background-color: transparent;"
                    + "-fx-background-radius: " + radiusCss + ";"
                    + "-fx-cursor: hand;");
        }
    }

    private void renderMetaball() {
        double w = tabsBox.getWidth() > 2.0 ? tabsBox.getWidth()
                : Math.max(120.0, tabs.size() * (TAB_WIDTH + TAB_SPACING));
        double h = tabsBox.getHeight() > 2.0 ? tabsBox.getHeight() : TAB_HEIGHT;
        String activeId = hoveredTabId != null ? hoveredTabId : selectedTabId.get();
        HBox activeCell = activeId != null ? tabNodes.get(activeId) : null;
        double activeWidth = activeCell != null && activeCell.getWidth() > 10.0 ? activeCell.getWidth() : TAB_WIDTH;
        double majorHalfSpan = Math.max(0.0, (activeWidth - 2.0 * CAPSULE_RADIUS) * 0.5);
        metaballLayer.renderPill(capsuleModel, w, h, majorHalfSpan, 0.0);
    }
}
