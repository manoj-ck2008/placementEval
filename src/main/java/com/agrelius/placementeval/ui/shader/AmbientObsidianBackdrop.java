package com.agrelius.placementeval.ui.shader;

import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.nio.IntBuffer;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;

/**
 * Pure JavaFX PixelBuffer<IntBuffer> ambient Obsidian Copper backdrop with slow atmospheric
 * warm copper pools and zero per-frame heap allocations.
 */
public class AmbientObsidianBackdrop extends StackPane {

    private static final int BUFFER_WIDTH = 320;
    private static final int BUFFER_HEIGHT = 180;

    private final int[] pixels = new int[BUFFER_WIDTH * BUFFER_HEIGHT];
    private final IntBuffer intBuffer = IntBuffer.wrap(pixels);
    private PixelBuffer<IntBuffer> pixelBuffer;
    private ImageView imageView;
    private AnimationTimer timer;

    private boolean reducedMotion = false;
    private long startNanos = -1L;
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
            imageView.setSmooth(true);
            imageView.setManaged(false);
            imageView.fitWidthProperty().bind(widthProperty());
            imageView.fitHeightProperty().bind(heightProperty());
            getChildren().add(imageView);
        } catch (RuntimeException | LinkageError ignored) {
            // Headless unit-test fallback: pixel array still updates deterministically
            pixelBuffer = null;
        }
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        if (reducedMotion) {
            stop();
            renderAtTime(0.0);
        }
    }

    public void start() {
        if (reducedMotion || pixelBuffer == null) {
            renderAtTime(0.0);
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            return;
        }
        if (timer == null) {
            timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (startNanos < 0L) {
                        startNanos = now;
                    }
                    double elapsed = (now - startNanos) * 1e-9;
                    if (elapsed - currentTimeSeconds >= 1.0 / 30.0) {
                        renderAtTime(elapsed);
                    }
                }
            };
        }
        timer.start();
    }

    public void stop() {
        if (timer != null && Platform.isFxApplicationThread()) {
            timer.stop();
        }
    }

    /**
     * Renders the ambient Obsidian Copper field at {@code timeSeconds} into the reused pixel buffer.
     */
    public final void renderAtTime(double timeSeconds) {
        double t = Double.isFinite(timeSeconds) ? timeSeconds : 0.0;
        this.currentTimeSeconds = t;

        // Subtle drifting warm copper and patina bronze atmospheric centers
        double cx1 = 0.22 + 0.05 * Math.sin(t * 0.22);
        double cy1 = 0.24 + 0.04 * Math.cos(t * 0.17);

        double cx2 = 0.78 + 0.06 * Math.cos(t * 0.19);
        double cy2 = 0.72 + 0.05 * Math.sin(t * 0.15);

        double cx3 = 0.52 + 0.04 * Math.sin(t * 0.13 + 1.4);
        double cy3 = 0.16 + 0.03 * Math.cos(t * 0.21);

        for (int y = 0; y < BUFFER_HEIGHT; y++) {
            double v = (double) y / (BUFFER_HEIGHT - 1);
            int rowOffset = y * BUFFER_WIDTH;

            // Base obsidian vertical gradient (#070709 -> #0E0E12)
            double baseR = 7.0 + 7.0 * v;
            double baseG = 7.0 + 7.0 * v;
            double baseB = 9.0 + 9.0 * v;

            for (int x = 0; x < BUFFER_WIDTH; x++) {
                double u = (double) x / (BUFFER_WIDTH - 1);

                double d1 = (u - cx1) * (u - cx1) * 1.4 + (v - cy1) * (v - cy1);
                double d2 = (u - cx2) * (u - cx2) * 1.3 + (v - cy2) * (v - cy2);
                double d3 = (u - cx3) * (u - cx3) * 1.6 + (v - cy3) * (v - cy3);

                double glowCopper = Math.exp(-d1 * 7.5);
                double glowBronze = Math.exp(-d2 * 6.0);
                double glowHighlight = Math.exp(-d3 * 12.0);

                // Subtle architectural diagonal contour sheen
                double contour = 0.5 + 0.5 * Math.sin((u * 3.1 + v * 2.2) * Math.PI + t * 0.15);
                double sheen = contour * 0.04;

                double r = baseR + glowCopper * 54.0 + glowBronze * 28.0 + glowHighlight * 26.0 + sheen * 24.0;
                double g = baseG + glowCopper * 30.0 + glowBronze * 15.0 + glowHighlight * 18.0 + sheen * 15.0;
                double b = baseB + glowCopper * 16.0 + glowBronze * 9.0 + glowHighlight * 11.0 + sheen * 10.0;

                int ir = clampByte(r);
                int ig = clampByte(g);
                int ib = clampByte(b);
                pixels[rowOffset + x] = 0xFF000000 | (ir << 16) | (ig << 8) | ib;
            }
        }

        if (pixelBuffer != null && Platform.isFxApplicationThread()) {
            pixelBuffer.updateBuffer(pb -> null);
        }
    }

    /**
     * Bilinearly samples an opaque ARGB pixel from the backdrop at normalized coordinates (u, v) in [0, 1].
     */
    public int sampleNormalizedArgb(double u, double v) {
        double cu = SdfRefractionKernel.clamp(u, 0.0, 1.0);
        double cv = SdfRefractionKernel.clamp(v, 0.0, 1.0);

        double fx = cu * (BUFFER_WIDTH - 1);
        double fy = cv * (BUFFER_HEIGHT - 1);
        int x0 = (int) fx;
        int y0 = (int) fy;
        int x1 = Math.min(BUFFER_WIDTH - 1, x0 + 1);
        int y1 = Math.min(BUFFER_HEIGHT - 1, y0 + 1);

        double tx = fx - x0;
        double ty = fy - y0;

        int c00 = pixels[y0 * BUFFER_WIDTH + x0];
        int c10 = pixels[y0 * BUFFER_WIDTH + x1];
        int c01 = pixels[y1 * BUFFER_WIDTH + x0];
        int c11 = pixels[y1 * BUFFER_WIDTH + x1];

        int r = bilerpChannel(c00, c10, c01, c11, 16, tx, ty);
        int g = bilerpChannel(c00, c10, c01, c11, 8, tx, ty);
        int b = bilerpChannel(c00, c10, c01, c11, 0, tx, ty);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int bilerpChannel(
            int c00, int c10, int c01, int c11, int shift, double tx, double ty) {
        double v00 = (c00 >>> shift) & 0xFF;
        double v10 = (c10 >>> shift) & 0xFF;
        double v01 = (c01 >>> shift) & 0xFF;
        double v11 = (c11 >>> shift) & 0xFF;
        double top = v00 + (v10 - v00) * tx;
        double bot = v01 + (v11 - v01) * tx;
        return clampByte(top + (bot - top) * ty);
    }

    private static int clampByte(double value) {
        int iv = (int) Math.round(value);
        if (iv < 0) {
            return 0;
        }
        return Math.min(255, iv);
    }
}
