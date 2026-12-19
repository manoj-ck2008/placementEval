package com.agrelius.placementeval.ui.nav;

import com.agrelius.placementeval.ui.physics.GooeyCapsuleModel;
import com.agrelius.placementeval.ui.shader.SdfRefractionKernel;
import java.nio.IntBuffer;
import java.util.Arrays;
import javafx.application.Platform;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

/**
 * Shared PixelBuffer<IntBuffer> sliding pill indicator renderer for GooeyNavRail and GooeyTabStrip.
 * Renders a crisp rounded surface pill with a sharp Burnished Copper accent bar driven by
 * GooeyCapsuleModel spring positions, with zero circular metaball blobs.
 */
final class GooeyMetaballLayer extends ImageView {

    private int bufWidth = 0;
    private int bufHeight = 0;
    private int[] pixels;
    private IntBuffer intBuffer;
    private PixelBuffer<IntBuffer> pixelBuffer;

    GooeyMetaballLayer() {
        setManaged(false);
        setMouseTransparent(true);
        setPreserveRatio(false);
        setSmooth(true);
    }

    void resizeBuffer(int width, int height) {
        int safeW = Math.max(1, width);
        int safeH = Math.max(1, height);
        if (safeW == bufWidth && safeH == bufHeight && pixels != null) {
            return;
        }
        bufWidth = safeW;
        bufHeight = safeH;
        pixels = new int[safeW * safeH];
        intBuffer = IntBuffer.wrap(pixels);
        setFitWidth(safeW);
        setFitHeight(safeH);

        try {
            pixelBuffer = new PixelBuffer<>(safeW, safeH, intBuffer, PixelFormat.getIntArgbPreInstance());
            setImage(new WritableImage(pixelBuffer));
        } catch (RuntimeException | LinkageError ignored) {
            pixelBuffer = null;
        }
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
        if (w != bufWidth || h != bufHeight) {
            resizeBuffer(w, h);
        }
        Arrays.fill(pixels, 0);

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
            pillCx = SdfRefractionKernel.clamp(crossCenter, pillW * 0.5, w - pillW * 0.5);
            pillCy = SdfRefractionKernel.clamp(centerAxis, pillH * 0.5, h - pillH * 0.5);
            cornerRadius = 10.0;
        } else {
            pillW = Math.max(60.0, Math.min(w - 2.0, 2.0 * (majorHalfSpan + model.radius())));
            pillH = Math.max(28.0, Math.min(h - 2.0, model.radius() * 1.9));
            pillCx = SdfRefractionKernel.clamp(centerAxis, pillW * 0.5, w - pillW * 0.5);
            pillCy = SdfRefractionKernel.clamp(crossCenter, pillH * 0.5, h - pillH * 0.5);
            cornerRadius = 9.0;
        }

        double left = pillCx - pillW * 0.5;
        double top = pillCy - pillH * 0.5;
        int xStart = Math.max(0, (int) Math.floor(left) - 2);
        int xEnd = Math.min(w - 1, (int) Math.ceil(left + pillW) + 2);
        int yStart = Math.max(0, (int) Math.floor(top) - 2);
        int yEnd = Math.min(h - 1, (int) Math.ceil(top + pillH) + 2);

        for (int y = yStart; y <= yEnd; y++) {
            int rowOffset = y * w;
            double py = y - top;
            for (int x = xStart; x <= xEnd; x++) {
                double px = x - left;
                double d = SdfRefractionKernel.roundedBoxSdf(px, py, pillW, pillH, cornerRadius);
                if (d >= 0.85) {
                    continue;
                }
                double coverage = SdfRefractionKernel.clamp(0.75 - d, 0.0, 1.0);

                // Clean elevated dark surface (#1F1E28) with subtle border
                double r = 31.0;
                double g = 30.0;
                double b = 40.0;
                double alpha = 0.94 * coverage;

                if (d > -1.1) {
                    // Crisp 1px perimeter border
                    r = 96.0;
                    g = 72.0;
                    b = 54.0;
                    alpha = 0.85 * coverage;
                }

                if (vertical) {
                    // Sharp 3px Burnished Copper (#D98A4E) left accent bar
                    double accentTop = pillH * 0.22;
                    double accentBot = pillH * 0.78;
                    if (px >= 1.5 && px <= 4.5 && py >= accentTop && py <= accentBot) {
                        r = 217.0;
                        g = 138.0;
                        b = 78.0;
                        alpha = 1.0 * coverage;
                    }
                } else {
                    // Sharp 2px Burnished Copper (#D98A4E) bottom active bar
                    double accentLeft = pillW * 0.18;
                    double accentRight = pillW * 0.82;
                    if (py >= pillH - 2.6 && py <= pillH - 0.5 && px >= accentLeft && px <= accentRight) {
                        r = 217.0;
                        g = 138.0;
                        b = 78.0;
                        alpha = 1.0 * coverage;
                    }
                }

                int aByte = clampByte(alpha * 255.0);
                int rPre = Math.min(aByte, clampByte(r * alpha));
                int gPre = Math.min(aByte, clampByte(g * alpha));
                int bPre = Math.min(aByte, clampByte(b * alpha));
                pixels[rowOffset + x] = (aByte << 24) | (rPre << 16) | (gPre << 8) | bPre;
            }
        }

        if (pixelBuffer != null && Platform.isFxApplicationThread()) {
            pixelBuffer.updateBuffer(pb -> null);
        }
    }

    int pixelAt(int x, int y) {
        if (pixels == null || x < 0 || y < 0 || x >= bufWidth || y >= bufHeight) {
            return 0;
        }
        return pixels[y * bufWidth + x];
    }

    private static int clampByte(double value) {
        int iv = (int) Math.round(value);
        if (iv < 0) {
            return 0;
        }
        return Math.min(255, iv);
    }
}
