package com.agrelius.placementeval.ui.shader;

/**
 * Pure math kernel for aspect-corrected rounded-box SDF, precomputed inward surface normal LUTs,
 * convex lens magnification, 3-tap Snell RGB chromatic dispersion, and pointer-reactive Fresnel rims.
 */
public final class SdfRefractionKernel {

    public static final double IOR_RED = 1.012;
    public static final double IOR_GREEN = 1.018;
    public static final double IOR_BLUE = 1.024;

    public static final double MIN_CONVEX_MAGNIFICATION = 0.96;
    public static final double MAX_CONVEX_MAGNIFICATION = 1.0;

    private static final double DISPERSION_SCALE = 950.0;

    /**
     * Precomputed per-pixel geometry LUT for a refractive glass panel.
     */
    public record RefractionLut(
            int width,
            int height,
            double cornerRadius,
            double bevelWidth,
            float[] sdf,
            float[] normalX,
            float[] normalY,
            float[] edgeAlpha
    ) {
    }

    private SdfRefractionKernel() {
    }

    /**
     * Evaluates aspect-corrected rounded-box signed distance in pixel space.
     * Negative values lie inside the panel, zero lies on the boundary, positive values lie outside.
     */
    public static double roundedBoxSdf(double px, double py, double width, double height, double cornerRadius) {
        if (width <= 0.0 || height <= 0.0) {
            return 0.0;
        }
        double r = clampRadius(width, height, cornerRadius);
        double cx = width * 0.5;
        double cy = height * 0.5;
        double bx = cx - r;
        double by = cy - r;

        double qx = Math.abs(px - cx) - bx;
        double qy = Math.abs(py - cy) - by;

        double outDist = Math.hypot(Math.max(qx, 0.0), Math.max(qy, 0.0));
        double inDist = Math.min(Math.max(qx, qy), 0.0);
        return outDist + inDist - r;
    }

    /**
     * Builds the reusable 1D array LUTs for a glass pane of dimensions (width x height).
     */
    public static RefractionLut buildLut(int width, int height, double cornerRadius, double bevelWidth) {
        int safeW = Math.max(1, width);
        int safeH = Math.max(1, height);
        double r = clampRadius(safeW, safeH, cornerRadius);
        double cx = safeW * 0.5;
        double cy = safeH * 0.5;
        double bx = cx - r;
        double by = cy - r;

        int total = safeW * safeH;
        float[] sdf = new float[total];
        float[] normalX = new float[total];
        float[] normalY = new float[total];
        float[] edgeAlpha = new float[total];

        for (int y = 0; y < safeH; y++) {
            double dy = y - cy;
            double sy = dy >= 0.0 ? 1.0 : -1.0;
            double qy = Math.abs(dy) - by;
            int rowOffset = y * safeW;

            for (int x = 0; x < safeW; x++) {
                double dx = x - cx;
                double sx = dx >= 0.0 ? 1.0 : -1.0;
                double qx = Math.abs(dx) - bx;

                double outDist = Math.hypot(Math.max(qx, 0.0), Math.max(qy, 0.0));
                double inDist = Math.min(Math.max(qx, qy), 0.0);
                double d = outDist + inDist - r;

                double ox;
                double oy;
                if (qx > 0.0 && qy > 0.0) {
                    double invLen = 1.0 / Math.max(1e-6, outDist);
                    ox = sx * qx * invLen;
                    oy = sy * qy * invLen;
                } else if (qx > qy) {
                    ox = sx;
                    oy = 0.0;
                } else {
                    ox = 0.0;
                    oy = sy;
                }

                int idx = rowOffset + x;
                sdf[idx] = (float) d;
                // Store inward unit normal (-outward)
                normalX[idx] = (float) (-ox);
                normalY[idx] = (float) (-oy);
                edgeAlpha[idx] = (float) clamp(0.75 - d, 0.0, 1.0);
            }
        }

        return new RefractionLut(safeW, safeH, r, bevelWidth, sdf, normalX, normalY, edgeAlpha);
    }

    /**
     * Computes convex lens magnification factor in [0.96, 1.0], strongest at center and 1.0 at rim.
     */
    public static double convexMagnification(double sdf, double halfMinDimension) {
        if (sdf >= 0.0 || halfMinDimension <= 0.0) {
            return MAX_CONVEX_MAGNIFICATION;
        }
        double depth = clamp(-sdf / halfMinDimension, 0.0, 1.0);
        double dome = depth * depth * (3.0 - 2.0 * depth);
        return MAX_CONVEX_MAGNIFICATION - (MAX_CONVEX_MAGNIFICATION - MIN_CONVEX_MAGNIFICATION) * dome;
    }

    /**
     * Computes Snell dispersion displacement magnitude along the inward bevel normal for a channel IOR.
     */
    public static double snellOffsetMagnitude(double sdf, double bevelWidth, double ior) {
        if (sdf > 0.0 || bevelWidth <= 0.0 || sdf <= -bevelWidth) {
            return 0.0;
        }
        double t = 1.0 + (sdf / bevelWidth);
        double smoothBevel = t * t * (3.0 - 2.0 * t);
        return smoothBevel * (ior - 1.0) * DISPERSION_SCALE;
    }

    /**
     * Evaluates pointer-reactive Fresnel rim intensity in [0.0, 1.0] along the glass bevel.
     */
    public static double fresnelRim(
            double sdf,
            double bevelWidth,
            double normalX,
            double normalY,
            double px,
            double py,
            double pointerX,
            double pointerY) {
        if (sdf > 1.0 || bevelWidth <= 0.0 || sdf <= -bevelWidth) {
            return 0.0;
        }
        double rimProximity = 1.0 - clamp(-sdf / bevelWidth, 0.0, 1.0);
        double baseFresnel = Math.pow(rimProximity, 2.4);

        double dx = pointerX - px;
        double dy = pointerY - py;
        double distSq = dx * dx + dy * dy;
        double pointerRadius = Math.max(48.0, bevelWidth * 3.0);
        double proximity = 1.0 / (1.0 + distSq / (pointerRadius * pointerRadius));

        double len = Math.hypot(dx, dy);
        double directional = 0.0;
        if (len > 1e-4) {
            double dot = (normalX * dx + normalY * dy) / len;
            directional = Math.max(0.0, dot) * 0.15;
        }

        return clamp(baseFresnel * (0.24 + 0.68 * proximity + directional), 0.0, 1.0);
    }

    private static double clampRadius(double width, double height, double cornerRadius) {
        return Math.max(0.0, Math.min(cornerRadius, 0.5 * Math.min(width, height)));
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
