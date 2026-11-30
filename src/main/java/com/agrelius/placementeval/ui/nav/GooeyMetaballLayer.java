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
 * Shared PixelBuffer<IntBuffer> metaball iso-surface renderer for GooeyNavRail and GooeyTabStrip.
 * Renders the molten Burnished Copper and Warm Ivory droplet bridge from GooeyCapsuleModel.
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
        int w = (int) Math.round(width);
        int h = (int) Math.round(height);
        if (w <= 2 || h <= 2 || model == null) {
            return;
        }
        if (w != bufWidth || h != bufHeight) {
            resizeBuffer(w, h);
        }
        Arrays.fill(pixels, 0);

        double t = model.isoThreshold();
        double minField = t - 0.16;
        double maxField = t + 0.16;
        double pad = model.radius() * 1.8;

        int xStart;
        int xEnd;
        int yStart;
        int yEnd;
        if (model.axis() == GooeyCapsuleModel.Axis.VERTICAL) {
            xStart = Math.max(0, (int) Math.floor(model.crossCenter() - pad));
            xEnd = Math.min(w - 1, (int) Math.ceil(model.crossCenter() + pad));
            yStart = Math.max(0, (int) Math.floor(model.minAxisPosition() - pad));
            yEnd = Math.min(h - 1, (int) Math.ceil(model.maxAxisPosition() + pad));
        } else {
            xStart = Math.max(0, (int) Math.floor(model.minAxisPosition() - pad));
            xEnd = Math.min(w - 1, (int) Math.ceil(model.maxAxisPosition() + pad));
            yStart = Math.max(0, (int) Math.floor(model.crossCenter() - pad));
            yEnd = Math.min(h - 1, (int) Math.ceil(model.crossCenter() + pad));
        }

        for (int y = yStart; y <= yEnd; y++) {
            int rowOffset = y * w;
            for (int x = xStart; x <= xEnd; x++) {
                double f = model.evaluateField(x, y);
                if (f <= minField) {
                    continue;
                }
                double coverage = SdfRefractionKernel.clamp((f - minField) / (maxField - minField), 0.0, 1.0);
                coverage = coverage * coverage * (3.0 - 2.0 * coverage);

                // Molten Burnished Copper core (#D98A4E) -> Copper Highlight (#F0B07B) -> Warm Ivory rim (#F4EFE6)
                double rimMix = SdfRefractionKernel.clamp(1.0 - Math.abs(f - t) / 0.35, 0.0, 1.0);
                double coreMix = SdfRefractionKernel.clamp((f - t) * 0.45, 0.0, 1.0);

                double r = 217.0 + coreMix * 23.0 + rimMix * 26.0;
                double g = 138.0 + coreMix * 38.0 + rimMix * 62.0;
                double b = 78.0 + coreMix * 45.0 + rimMix * 84.0;

                double alpha = coverage * (0.26 + 0.14 * rimMix);
                int aByte = clampByte(alpha * 255.0);
                int rPre = Math.min(aByte, clampByte(Math.min(255.0, r) * alpha));
                int gPre = Math.min(aByte, clampByte(Math.min(255.0, g) * alpha));
                int bPre = Math.min(aByte, clampByte(Math.min(255.0, b) * alpha));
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
