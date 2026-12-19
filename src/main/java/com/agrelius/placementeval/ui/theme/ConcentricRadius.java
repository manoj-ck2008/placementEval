package com.agrelius.placementeval.ui.theme;

/**
 * Enforces optical concentric corner radii across nested cards, containers, and controls.
 * Every nested container satisfies innerRadius = Math.max(0.0, outerRadius - padding).
 */
public final class ConcentricRadius {

    private ConcentricRadius() {
    }

    /**
     * Computes the concentric inner radius given an outer container radius and inset padding.
     */
    public static double inner(double outerRadius, double padding) {
        requireNonNegativeFinite(outerRadius, "outerRadius");
        requireNonNegativeFinite(padding, "padding");
        return Math.max(0.0, outerRadius - padding);
    }

    /**
     * Computes the concentric outer radius given an inner corner radius and inset padding.
     */
    public static double outer(double innerRadius, double padding) {
        requireNonNegativeFinite(innerRadius, "innerRadius");
        requireNonNegativeFinite(padding, "padding");
        return innerRadius + padding;
    }

    /**
     * Applies two concentric inset padding layers from outermost container inward.
     */
    public static double nested(double outerRadius, double padding1, double padding2) {
        return nested(outerRadius, new double[]{padding1, padding2});
    }

    /**
     * Applies multiple concentric inset padding layers from outermost container inward.
     */
    public static double nested(double outerRadius, double[] paddings) {
        requireNonNegativeFinite(outerRadius, "outerRadius");
        double current = outerRadius;
        if (paddings != null) {
            for (double pad : paddings) {
                current = inner(current, pad);
            }
        }
        return current;
    }

    private static void requireNonNegativeFinite(double value, String name) {
        if (!Double.isFinite(value) || value < 0.0) {
            throw new IllegalArgumentException(name + " must be finite and >= 0, got: " + value);
        }
    }
}
