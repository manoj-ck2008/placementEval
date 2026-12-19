package com.agrelius.placementeval.ui.shader;

import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.util.Locale;
import javafx.scene.Node;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * Clean elevated Obsidian Copper surface container with crisp 1px hairline border
 * and soft obsidian elevation shadow using standard JavaFX styling.
 */
public class RefractiveGlassPane extends StackPane {

    private final AmbientObsidianBackdrop backdrop;
    private final StackPane contentSlot = new StackPane();

    private double cornerRadius;
    private double bevelWidth = 12.0;
    private boolean reducedMotion = false;

    public RefractiveGlassPane() {
        this(null, ObsidianCopperTokens.RADIUS_CARD);
    }

    public RefractiveGlassPane(AmbientObsidianBackdrop backdrop, double cornerRadius) {
        this.backdrop = backdrop;
        this.cornerRadius = Math.max(0.0, cornerRadius);

        getStyleClass().add("glass-panel");
        applySurfaceStyle();
        applyElevationShadow();

        contentSlot.setPickOnBounds(false);
        getChildren().add(contentSlot);
    }

    public void setContent(Node content) {
        contentSlot.getChildren().setAll(content);
    }

    public StackPane contentSlot() {
        return contentSlot;
    }

    public double getCornerRadius() {
        return cornerRadius;
    }

    public void setCornerRadius(double cornerRadius) {
        this.cornerRadius = Math.max(0.0, cornerRadius);
        applySurfaceStyle();
    }

    public double getBevelWidth() {
        return bevelWidth;
    }

    public void setBevelWidth(double bevelWidth) {
        this.bevelWidth = Math.max(4.0, bevelWidth);
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        applySurfaceStyle();
    }

    public void start() {
        // Pure CSS surface container requires no pixel buffer redraws.
    }

    public void stop() {
        // Static surface container requires no background timer.
    }

    public void dispose() {
        stop();
    }

    public void renderFrame(double pointerX, double pointerY) {
        // Kept as a no-op hook for callers; styling is managed declaratively via JavaFX CSS.
    }

    private void applySurfaceStyle() {
        String radiusPx = String.format(Locale.ROOT, "%.1fpx", cornerRadius);
        setStyle("-fx-background-color: " + ObsidianCopperTokens.SURFACE_CARD + ";"
                + "-fx-background-radius: " + radiusPx + ";"
                + "-fx-border-color: rgba(244, 239, 230, 0.11);"
                + "-fx-border-radius: " + radiusPx + ";"
                + "-fx-border-width: 1px;");
    }

    private void applyElevationShadow() {
        DropShadow shadow = new DropShadow();
        shadow.setBlurType(BlurType.GAUSSIAN);
        shadow.setColor(Color.rgb(0, 0, 0, 0.55));
        shadow.setRadius(18.0);
        shadow.setSpread(0.08);
        shadow.setOffsetX(0.0);
        shadow.setOffsetY(6.0);
        setEffect(shadow);
    }

    public AmbientObsidianBackdrop backdrop() {
        return backdrop;
    }
}
