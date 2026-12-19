package com.agrelius.placementeval.ui.nav;

import com.agrelius.placementeval.ui.physics.GooeyCapsuleModel;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.util.Locale;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;

/**
 * Pure JavaFX sliding pill indicator for GooeyNavRail and GooeyTabStrip.
 * Renders a crisp rounded surface pill with a Burnished Copper accent bar driven by
 * GooeyCapsuleModel positions.
 */
final class GooeyMetaballLayer extends Pane {

    private final Region pillRegion = new Region();
    private final Region accentBar = new Region();

    private double lastCornerRadius = -1.0;
    private double pillLeft;
    private double pillTop;
    private double pillWidth;
    private double pillHeight;

    GooeyMetaballLayer() {
        setManaged(false);
        setMouseTransparent(true);
        pillRegion.setManaged(false);
        pillRegion.setMouseTransparent(true);
        accentBar.setManaged(false);
        accentBar.setMouseTransparent(true);
        accentBar.setStyle("-fx-background-color: " + ObsidianCopperTokens.COPPER_PRIMARY
                + "; -fx-background-radius: 2px;");
        getChildren().addAll(pillRegion, accentBar);
    }

    void render(GooeyCapsuleModel model, double width, double height) {
        renderPill(model, width, height, 0.0, 0.0);
    }

    void renderPill(GooeyCapsuleModel model, double width, double height, double majorHalfSpan, double minorHalfSpan) {
        int w = (int) Math.round(width);
        int h = (int) Math.round(height);
        if (w <= 2 || h <= 2 || model == null) {
            return;
        }
        resizeRelocate(0.0, 0.0, w, h);

        boolean vertical = model.axis() == GooeyCapsuleModel.Axis.VERTICAL;
        double centerAxis = model.centerAxisPosition();
        double crossCenter = model.crossCenter();

        double pillW;
        double pillH;
        double pillCx;
        double pillCy;
        double cornerRadius;

        if (vertical) {
            pillW = Math.max(40.0, Math.min(w - 2.0, 2.0 * (minorHalfSpan + model.radius())));
            pillH = Math.max(30.0, Math.min(42.0, model.radius() * 1.9));
            pillCx = clamp(crossCenter, pillW * 0.5, w - pillW * 0.5);
            pillCy = clamp(centerAxis, pillH * 0.5, h - pillH * 0.5);
            cornerRadius = 10.0;
        } else {
            pillW = Math.max(60.0, Math.min(w - 2.0, 2.0 * (majorHalfSpan + model.radius())));
            pillH = Math.max(28.0, Math.min(h - 2.0, model.radius() * 1.9));
            pillCx = clamp(centerAxis, pillW * 0.5, w - pillW * 0.5);
            pillCy = clamp(crossCenter, pillH * 0.5, h - pillH * 0.5);
            cornerRadius = 9.0;
        }

        if (Math.abs(cornerRadius - lastCornerRadius) > 1e-6) {
            lastCornerRadius = cornerRadius;
            String radiusPx = String.format(Locale.ROOT, "%.1fpx", cornerRadius);
            pillRegion.setStyle("-fx-background-color: rgba(31, 30, 40, 0.94);"
                    + "-fx-background-radius: " + radiusPx + ";"
                    + "-fx-border-color: rgba(96, 72, 54, 0.85);"
                    + "-fx-border-radius: " + radiusPx + ";"
                    + "-fx-border-width: 1px;");
        }

        this.pillLeft = pillCx - pillW * 0.5;
        this.pillTop = pillCy - pillH * 0.5;
        this.pillWidth = pillW;
        this.pillHeight = pillH;

        pillRegion.resizeRelocate(pillLeft, pillTop, pillW, pillH);

        if (vertical) {
            double accentTop = pillTop + pillH * 0.22;
            double accentHeight = pillH * 0.56;
            accentBar.resizeRelocate(pillLeft + 1.5, accentTop, 3.0, accentHeight);
        } else {
            double accentLeft = pillLeft + pillW * 0.18;
            double accentWidth = pillW * 0.64;
            accentBar.resizeRelocate(accentLeft, pillTop + pillH - 2.6, accentWidth, 2.1);
        }
    }

    double pillLeft() {
        return pillLeft;
    }

    double pillTop() {
        return pillTop;
    }

    double pillWidth() {
        return pillWidth;
    }

    double pillHeight() {
        return pillHeight;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
