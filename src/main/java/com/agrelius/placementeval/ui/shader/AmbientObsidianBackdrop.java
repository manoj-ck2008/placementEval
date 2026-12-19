package com.agrelius.placementeval.ui.shader;

import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.nio.IntBuffer;
import java.util.Arrays;
import javafx.application.Platform;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;

/**
 * Pure JavaFX PixelBuffer<IntBuffer> calm Obsidian canvas backdrop without radial glow blobs
 * or distracting background patterns.
 */
public class AmbientObsidianBackdrop extends StackPane {

    private static final int BUFFER_WIDTH = 64;
    private static final int BUFFER_HEIGHT = 36;

    private final int[] pixels = new int[BUFFER_WIDTH * BUFFER_HEIGHT];
    private final IntBuffer intBuffer = IntBuffer.wrap(pixels);
    private PixelBuffer<IntBuffer> pixelBuffer;
    private ImageView imageView;

    private boolean reducedMotion = false;
    private double currentTimeSeconds = 0.0;

    public AmbientObsidianBackdrop() {
        getStyleClass().add("obsidian-shell");
        setStyle("-fx-background-color: " + ObsidianCopperTokens.BG_VOID + ";");
        initPixelBufferIfSupported();
        renderAtTime(0.0);
    }

    private void initPixelBufferIfSupported() {
        try {
            pixelBuffer = new PixelBuffer<>(
                    BUFFER_WIDTH,
                    BUFFER_HEIGHT,
                    intBuffer,
                    PixelFormat.getIntArgbPreInstance());
            WritableImage image = new WritableImage(pixelBuffer);
            imageView = new ImageView(image);
            imageView.setPreserveRatio(false);
            imageView.setSmooth(false);
            imageView.setManaged(false);
            imageView.fitWidthProperty().bind(widthProperty());
            imageView.fitHeightProperty().bind(heightProperty());
            getChildren().add(imageView);
        } catch (RuntimeException | LinkageError ignored) {
            pixelBuffer = null;
        }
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
     * Fills the backdrop buffer cleanly with the canonical Void Obsidian surface color.
     */
    public final void renderAtTime(double timeSeconds) {
        this.currentTimeSeconds = Double.isFinite(timeSeconds) ? timeSeconds : 0.0;
        Arrays.fill(pixels, ObsidianCopperTokens.ARGB_BG_VOID);

        if (pixelBuffer != null && Platform.isFxApplicationThread()) {
            pixelBuffer.updateBuffer(pb -> null);
        }
    }

    /**
     * Samples an opaque ARGB pixel from the backdrop at normalized coordinates (u, v) in [0, 1].
     */
    public int sampleNormalizedArgb(double u, double v) {
        double cu = SdfRefractionKernel.clamp(u, 0.0, 1.0);
        double cv = SdfRefractionKernel.clamp(v, 0.0, 1.0);
        int x = Math.min(BUFFER_WIDTH - 1, Math.max(0, (int) Math.round(cu * (BUFFER_WIDTH - 1))));
        int y = Math.min(BUFFER_HEIGHT - 1, Math.max(0, (int) Math.round(cv * (BUFFER_HEIGHT - 1))));
        return pixels[y * BUFFER_WIDTH + x];
    }

    public double currentTimeSeconds() {
        return currentTimeSeconds;
    }
}
