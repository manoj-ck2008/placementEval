package com.agrelius.placementeval.ui.shader;

import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.nio.IntBuffer;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;

/**
 * Pure JavaFX refractive glass container using reusable PixelBuffer<IntBuffer>, precomputed
 * rounded-box SDF bevel normal LUTs, convex lens magnification, 3-tap Snell RGB chromatic
 * dispersion (nR=1.012, nG=1.018, nB=1.024), and pointer-reactive Copper/Ivory Fresnel rims.
 */
public class RefractiveGlassPane extends StackPane {

    private static final double DEFAULT_BEVEL_WIDTH = 18.0;
    private static final double GLASS_TINT_ALPHA = 0.72;
    private static final double GLASS_BASE_OPACITY = 0.90;

    private final AmbientObsidianBackdrop backdrop;
    private final StackPane contentSlot = new StackPane();
    private final ImageView glassLayer = new ImageView();
    private final SpringPhysicsEngine pointerSprings = new SpringPhysicsEngine();
    private final SpringPhysicsEngine.SpringChannel pointerXChannel;
    private final SpringPhysicsEngine.SpringChannel pointerYChannel;

    private double cornerRadius;
    private double bevelWidth = DEFAULT_BEVEL_WIDTH;
    private boolean reducedMotion = false;
    private boolean dirty = true;

    private int bufferWidth = 0;
    private int bufferHeight = 0;
    private int[] pixels;
    private IntBuffer intBuffer;
    private PixelBuffer<IntBuffer> pixelBuffer;
    private SdfRefractionKernel.RefractionLut lut;

    private AnimationTimer renderTimer;
    private long lastNanos = -1L;

    public RefractiveGlassPane() {
        this(null, ObsidianCopperTokens.RADIUS_CARD);
    }

    public RefractiveGlassPane(AmbientObsidianBackdrop backdrop, double cornerRadius) {
        this.backdrop = backdrop;
        this.cornerRadius = Math.max(0.0, cornerRadius);
        this.pointerXChannel = pointerSprings.createChannel(0.0, SpringPhysicsEngine.SPRING_GENTLE);
        this.pointerYChannel = pointerSprings.createChannel(0.0, SpringPhysicsEngine.SPRING_GENTLE);

        getStyleClass().add("glass-panel");
        applyFallbackStyle();

        glassLayer.setManaged(false);
        glassLayer.setMouseTransparent(true);
        glassLayer.setPreserveRatio(false);
        glassLayer.setSmooth(true);

        contentSlot.setPickOnBounds(false);
        getChildren().addAll(glassLayer, contentSlot);

        setOnMouseMoved(event -> {
            pointerXChannel.setTarget(event.getX());
            pointerYChannel.setTarget(event.getY());
            dirty = true;
        });

        setOnMouseExited(event -> {
            pointerXChannel.setTarget(getWidth() * 0.35);
            pointerYChannel.setTarget(getHeight() * 0.20);
            dirty = true;
        });

        widthProperty().addListener((obs, oldV, newV) -> markResizeDirty());
        heightProperty().addListener((obs, oldV, newV) -> markResizeDirty());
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
        applyFallbackStyle();
        markResizeDirty();
    }

    public double getBevelWidth() {
        return bevelWidth;
    }

    public void setBevelWidth(double bevelWidth) {
        this.bevelWidth = Math.max(4.0, bevelWidth);
        markResizeDirty();
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        pointerSprings.setReducedMotion(reducedMotion);
        if (reducedMotion) {
            stop();
            applyFallbackStyle();
        }
        dirty = true;
    }

    public void start() {
        if (reducedMotion || !Platform.isFxApplicationThread()) {
            return;
        }
        if (renderTimer == null) {
            renderTimer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (lastNanos < 0L) {
                        lastNanos = now;
                        return;
                    }
                    double dt = Math.min(0.05, (now - lastNanos) * 1e-9);
                    lastNanos = now;
                    pointerSprings.step(dt);
                    if (dirty || !pointerSprings.allSettled()) {
                        renderFrame(pointerXChannel.position(), pointerYChannel.position());
                    }
                }
            };
        }
        lastNanos = -1L;
        renderTimer.start();
    }

    public void stop() {
        lastNanos = -1L;
        if (renderTimer != null && Platform.isFxApplicationThread()) {
            renderTimer.stop();
        }
    }

    public void dispose() {
        stop();
    }

    public int bufferWidth() {
        return bufferWidth;
    }

    public int bufferHeight() {
        return bufferHeight;
    }

    /**
     * Returns the premultiplied ARGB pixel at (x, y) from the latest rendered frame, or 0 if out of bounds.
     */
    public int pixelAt(int x, int y) {
        if (pixels == null || x < 0 || y < 0 || x >= bufferWidth || y >= bufferHeight) {
            return 0;
        }
        return pixels[y * bufferWidth + x];
    }

    /**
     * Rebuilds the reusable PixelBuffer and SDF LUT only when dimensions change, then evaluates
     * Snell RGB dispersion and pointer-reactive Fresnel lighting without per-frame heap allocations.
     */
    public void renderFrame(double pointerX, double pointerY) {
        int w = (int) Math.round(getWidth());
        int h = (int) Math.round(getHeight());
        if (w <= 2 || h <= 2) {
            return;
        }

        if (w != bufferWidth || h != bufferHeight || lut == null) {
            if (!allocateBuffers(w, h)) {
                return;
            }
        }

        double[] uvBounds = resolveNormalizedPaneBounds();
        double uMin = uvBounds[0];
        double vMin = uvBounds[1];
        double uSpan = uvBounds[2];
        double vSpan = uvBounds[3];

        double halfMinDim = 0.5 * Math.min(w, h);
        double cx = w * 0.5;
        double cy = h * 0.5;

        float[] sdf = lut.sdf();
        float[] nxLut = lut.normalX();
        float[] nyLut = lut.normalY();
        float[] edgeAlpha = lut.edgeAlpha();

        for (int y = 0; y < h; y++) {
            int rowOffset = y * w;
            for (int x = 0; x < w; x++) {
                int idx = rowOffset + x;
                float alphaMask = edgeAlpha[idx];
                if (alphaMask <= 0.001f) {
                    pixels[idx] = 0;
                    continue;
                }

                double d = sdf[idx];
                double mag = SdfRefractionKernel.convexMagnification(d, halfMinDim);
                double baseSampleX = cx + (x - cx) * mag;
                double baseSampleY = cy + (y - cy) * mag;

                double nx = nxLut[idx];
                double ny = nyLut[idx];

                double dispR = SdfRefractionKernel.snellOffsetMagnitude(d, bevelWidth, SdfRefractionKernel.IOR_RED);
                double dispG = SdfRefractionKernel.snellOffsetMagnitude(d, bevelWidth, SdfRefractionKernel.IOR_GREEN);
                double dispB = SdfRefractionKernel.snellOffsetMagnitude(d, bevelWidth, SdfRefractionKernel.IOR_BLUE);

                int rSample = sampleBackdropChannel(
                        uMin + ((baseSampleX + nx * dispR) / w) * uSpan,
                        vMin + ((baseSampleY + ny * dispR) / h) * vSpan,
                        16);
                int gSample = sampleBackdropChannel(
                        uMin + ((baseSampleX + nx * dispG) / w) * uSpan,
                        vMin + ((baseSampleY + ny * dispG) / h) * vSpan,
                        8);
                int bSample = sampleBackdropChannel(
                        uMin + ((baseSampleX + nx * dispB) / w) * uSpan,
                        vMin + ((baseSampleY + ny * dispB) / h) * vSpan,
                        0);

                // Blend obsidian surface tint (#15151B = 21, 21, 27)
                double bgWeight = 1.0 - GLASS_TINT_ALPHA;
                double r = rSample * bgWeight + 21.0 * GLASS_TINT_ALPHA;
                double g = gSample * bgWeight + 21.0 * GLASS_TINT_ALPHA;
                double b = bSample * bgWeight + 27.0 * GLASS_TINT_ALPHA;

                // Pointer-reactive Copper (#F0B07B) and Ivory (#F4EFE6) Fresnel rim
                double fresnel = SdfRefractionKernel.fresnelRim(
                        d, bevelWidth, nx, ny, x, y, pointerX, pointerY);
                if (fresnel > 0.001) {
                    double copperMix = fresnel * 0.42;
                    double ivoryMix = Math.pow(fresnel, 3.0) * 0.25;
                    r += copperMix * 240.0 + ivoryMix * 244.0;
                    g += copperMix * 176.0 + ivoryMix * 239.0;
                    b += copperMix * 123.0 + ivoryMix * 230.0;
                }

                // Crisp 1.25px outer copper-bronze rim hairline
                if (d > -1.35 && d <= 0.4) {
                    double borderWeight = 0.55;
                    r = r * (1.0 - borderWeight) + 217.0 * borderWeight;
                    g = g * (1.0 - borderWeight) + 138.0 * borderWeight;
                    b = b * (1.0 - borderWeight) + 78.0 * borderWeight;
                }

                double outAlpha = GLASS_BASE_OPACITY * alphaMask;
                int aByte = clampByte(outAlpha * 255.0);
                int rPremul = Math.min(aByte, clampByte(Math.min(255.0, r) * outAlpha));
                int gPremul = Math.min(aByte, clampByte(Math.min(255.0, g) * outAlpha));
                int bPremul = Math.min(aByte, clampByte(Math.min(255.0, b) * outAlpha));
                pixels[idx] = (aByte << 24) | (rPremul << 16) | (gPremul << 8) | bPremul;
            }
        }

        if (pixelBuffer != null && Platform.isFxApplicationThread()) {
            pixelBuffer.updateBuffer(pb -> null);
        }
        dirty = false;
    }

    private boolean allocateBuffers(int w, int h) {
        pixels = new int[w * h];
        intBuffer = IntBuffer.wrap(pixels);
        lut = SdfRefractionKernel.buildLut(w, h, cornerRadius, bevelWidth);
        bufferWidth = w;
        bufferHeight = h;

        try {
            pixelBuffer = new PixelBuffer<>(w, h, intBuffer, PixelFormat.getIntArgbPreInstance());
            WritableImage image = new WritableImage(pixelBuffer);
            glassLayer.setImage(image);
            glassLayer.setFitWidth(w);
            glassLayer.setFitHeight(h);
        } catch (RuntimeException | LinkageError ignored) {
            pixelBuffer = null;
        }
        return true;
    }

    private double[] resolveNormalizedPaneBounds() {
        if (backdrop != null && backdrop.getWidth() > 1.0 && backdrop.getHeight() > 1.0 && getScene() != null) {
            Bounds paneScene = localToScene(getBoundsInLocal());
            Bounds backdropScene = backdrop.localToScene(backdrop.getBoundsInLocal());
            double uMin = (paneScene.getMinX() - backdropScene.getMinX()) / backdrop.getWidth();
            double vMin = (paneScene.getMinY() - backdropScene.getMinY()) / backdrop.getHeight();
            double uSpan = getWidth() / backdrop.getWidth();
            double vSpan = getHeight() / backdrop.getHeight();
            return new double[] {uMin, vMin, uSpan, vSpan};
        }
        return new double[] {0.1, 0.1, 0.8, 0.8};
    }

    private int sampleBackdropChannel(double u, double v, int shift) {
        if (backdrop != null) {
            return (backdrop.sampleNormalizedArgb(u, v) >>> shift) & 0xFF;
        }
        double cu = SdfRefractionKernel.clamp(u, 0.0, 1.0);
        double cv = SdfRefractionKernel.clamp(v, 0.0, 1.0);
        if (shift == 16) {
            return clampByte(14.0 + 30.0 * (1.0 - cu) * (1.0 - cv));
        }
        if (shift == 8) {
            return clampByte(14.0 + 18.0 * (1.0 - cu) * (1.0 - cv));
        }
        return clampByte(18.0 + 12.0 * (1.0 - cu));
    }

    private void markResizeDirty() {
        lut = null;
        dirty = true;
        pointerXChannel.snapTo(getWidth() * 0.35);
        pointerYChannel.snapTo(getHeight() * 0.20);
    }

    private void applyFallbackStyle() {
        String radiusPx = String.format("%.1fpx", cornerRadius);
        setStyle("-fx-background-color: rgba(21, 21, 27, 0.86);"
                + "-fx-background-radius: " + radiusPx + ";"
                + "-fx-border-color: rgba(217, 138, 78, 0.32);"
                + "-fx-border-radius: " + radiusPx + ";"
                + "-fx-border-width: 1px;");
    }

    private static int clampByte(double value) {
        int iv = (int) Math.round(value);
        if (iv < 0) {
            return 0;
        }
        return Math.min(255, iv);
    }
}
