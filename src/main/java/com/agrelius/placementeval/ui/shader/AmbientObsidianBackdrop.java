package com.agrelius.placementeval.ui.shader;

import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import javafx.scene.layout.StackPane;

/**
 * Pure JavaFX calm Obsidian canvas backdrop without radial glow blobs
 * or distracting background patterns.
 */
public class AmbientObsidianBackdrop extends StackPane {

    private boolean reducedMotion = false;
    private double currentTimeSeconds = 0.0;

    public AmbientObsidianBackdrop() {
        getStyleClass().add("obsidian-shell");
        setStyle("-fx-background-color: " + ObsidianCopperTokens.BG_VOID + ";");
        renderAtTime(0.0);
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        renderAtTime(0.0);
    }

    public void start() {
        renderAtTime(0.0);
    }

    public void stop() {
        // Calm static canvas requires no active animation timer.
    }

    /**
     * Records the current frame timestamp for callers coordinating theme visuals.
     */
    public final void renderAtTime(double timeSeconds) {
        this.currentTimeSeconds = Double.isFinite(timeSeconds) ? timeSeconds : 0.0;
    }

    public double currentTimeSeconds() {
        return currentTimeSeconds;
    }
}
