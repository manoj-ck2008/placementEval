package com.agrelius.placementeval.ui.shader;

import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import java.nio.IntBuffer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * Clean elevated Obsidian Copper surface container with crisp 1px hairline border,
 * subtle top-edge specular definition, and soft obsidian elevation shadow (zero lens warping
 * or glowing pointer spotlights).
 */
public class RefractiveGlassPane extends StackPane {

    private static final double SURFACE_ALPHA = 0.96;

    private final AmbientObsidianBackdrop backdrop;
    private final StackPane contentSlot = new StackPane();
    private final ImageView surfaceLayer = new ImageView();

    private double cornerRadius;
    private double bevelWidth = 12.0;
    private boolean reducedMotion = false;
    private boolean dirty = true;

    private int bufferWidth = 0;
    private int bufferHeight = 0;
    private int[] pixels;
    private IntBuffer intBuffer;
    private PixelBuffer<IntBuffer> pixelBuffer;
    private SdfRefractionKernel.RefractionLut lut;

    public RefractiveGlassPane() {
        this(null, ObsidianCopperTokens.RADIUS_CARD);
    }

    public RefractiveGlassPane(AmbientObsidianBackdrop backdrop, double cornerRadius) {
        this.backdrop = backdrop;
        this.cornerRadius = Math.max(0.0, cornerRadius);

        getStyleClass().add("glass-panel");
        applySurfaceStyle();
        applyElevationShadow();

        surfaceLayer.setManaged(false);
        surfaceLayer.setMouseTransparent(true);
        surfaceLayer.setPreserveRatio(false);
        surfaceLayer.setSmooth(true);

        contentSlot.setPickOnBounds(false);
        getChildren().addAll(surfaceLayer, contentSlot);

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
        applySurfaceStyle();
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
        applySurfaceStyle();
        dirty = true;
    }

    public void start() {
        if (Platform.isFxApplicationThread() && dirty) {
            renderFrame(0.0, 0.0);
        }
    }

    public void stop() {
        // Static surface container requires no background timer.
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
     * Renders a crisp rounded obsidian surface (#15151B) with subtle top-edge specular definition
     * and clean 1px border hairlines without heavy bevel halos or RGB dispersion.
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

        float[] sdf = lut.sdf();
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
                // Calm elevated Obsidian surface (#15151B)
                double r = 21.0;
                double g = 21.0;
                double b = 27.0;

                if (d > -1.15 && d <= 0.4) {
                    // Clean 1px hairline border with subtle warm stone/copper tint
                    r = 68.0;
                    g = 56.0;
                    b = 50.0;
                } else if (y <= 2 && d < -1.0) {
                    // Subtle 1px top-edge specular lift for crisp depth
                    r = 32.0;
                    g = 31.0;
                    b = 39.0;
                }

                double outAlpha = SURFACE_ALPHA * alphaMask;
                int aByte = clampByte(outAlpha * 255.0);
                int rPremul = Math.min(aByte, clampByte(r * outAlpha));
                int gPremul = Math.min(aByte, clampByte(g * outAlpha));
                int bPremul = Math.min(aByte, clampByte(b * outAlpha));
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
            surfaceLayer.setImage(image);
            surfaceLayer.setFitWidth(w);
            surfaceLayer.setFitHeight(h);
        } catch (RuntimeException | LinkageError ignored) {
            pixelBuffer = null;
        }
        return true;
    }

    private void markResizeDirty() {
        lut = null;
        dirty = true;
        if (Platform.isFxApplicationThread() && getWidth() > 2.0 && getHeight() > 2.0) {
            renderFrame(0.0, 0.0);
        }
    }

    private void applySurfaceStyle() {
        String radiusPx = String.format("%.1fpx", cornerRadius);
        setStyle("-fx-background-color: #15151B;"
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

    private static int clampByte(double value) {
        int iv = (int) Math.round(value);
        if (iv < 0) {
            return 0;
        }
        return Math.min(255, iv);
    }
}
