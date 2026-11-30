package com.agrelius.placementeval.ui.physics;

/**
 * Dual-spring asymmetric leading/trailing capsule model paired with an analytic 2D metaball
 * iso-surface evaluator F(x, y) >= T for viscous copper-glass navigation indicators.
 */
public final class GooeyCapsuleModel {

    public enum Axis {
        HORIZONTAL,
        VERTICAL
    }

    private static final double SINGULARITY_EPSILON = 1e-6;

    private final SpringPhysicsEngine engine;
    private final SpringPhysicsEngine.SpringChannel leadingSpring;
    private final SpringPhysicsEngine.SpringChannel trailingSpring;
    private final Axis axis;
    private double crossCenter;
    private double radius;
    private double isoThreshold;

    /**
     * Creates a horizontal gooey capsule model centered at (initialAxisPosition, crossCenter).
     */
    public GooeyCapsuleModel(double initialAxisPosition, double crossCenter, double radius, double isoThreshold) {
        this(initialAxisPosition, crossCenter, radius, isoThreshold, Axis.HORIZONTAL);
    }

    /**
     * Creates a gooey capsule model along the specified primary axis.
     */
    public GooeyCapsuleModel(
            double initialAxisPosition,
            double crossCenter,
            double radius,
            double isoThreshold,
            Axis axis) {
        if (!Double.isFinite(crossCenter) || !Double.isFinite(radius) || radius <= 0.0) {
            throw new IllegalArgumentException("crossCenter must be finite and radius > 0");
        }
        if (!Double.isFinite(isoThreshold) || isoThreshold <= 0.0) {
            throw new IllegalArgumentException("isoThreshold must be finite and > 0");
        }
        this.axis = axis == null ? Axis.HORIZONTAL : axis;
        this.crossCenter = crossCenter;
        this.radius = radius;
        this.isoThreshold = isoThreshold;

        this.engine = new SpringPhysicsEngine();
        this.leadingSpring = engine.createChannel(initialAxisPosition, SpringPhysicsEngine.SPRING_SNAPPY);
        this.trailingSpring = engine.createChannel(initialAxisPosition, SpringPhysicsEngine.SPRING_GOOEY);
    }

    public void setTargetPosition(double targetAxisPosition) {
        leadingSpring.setTarget(targetAxisPosition);
        trailingSpring.setTarget(targetAxisPosition);
    }

    public void setTargetPosition(double targetAxisPosition, double newCrossCenter) {
        if (!Double.isFinite(newCrossCenter)) {
            throw new IllegalArgumentException("crossCenter must be finite");
        }
        this.crossCenter = newCrossCenter;
        setTargetPosition(targetAxisPosition);
    }

    public void snapTo(double axisPosition) {
        leadingSpring.snapTo(axisPosition);
        trailingSpring.snapTo(axisPosition);
    }

    public void setReducedMotion(boolean reducedMotion) {
        engine.setReducedMotion(reducedMotion);
    }

    public void step(double dtSeconds) {
        engine.step(dtSeconds);
    }

    public boolean isSettled() {
        return engine.allSettled();
    }

    public double leadingPosition() {
        return leadingSpring.position();
    }

    public double trailingPosition() {
        return trailingSpring.position();
    }

    public double minAxisPosition() {
        return Math.min(leadingSpring.position(), trailingSpring.position());
    }

    public double maxAxisPosition() {
        return Math.max(leadingSpring.position(), trailingSpring.position());
    }

    public double centerAxisPosition() {
        return 0.5 * (leadingSpring.position() + trailingSpring.position());
    }

    public double spanLength() {
        return Math.abs(leadingSpring.position() - trailingSpring.position()) + 2.0 * radius;
    }

    public double crossCenter() {
        return crossCenter;
    }

    public double radius() {
        return radius;
    }

    public double isoThreshold() {
        return isoThreshold;
    }

    public Axis axis() {
        return axis;
    }

    /**
     * Evaluates the analytic 2D two-pole metaball potential field F(x, y).
     * At rest (leading == trailing), F(x, y) is radially symmetric around the capsule center
     * and satisfies F(center + radius) == 1.0.
     */
    public double evaluateField(double x, double y) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            return 0.0;
        }
        double ax;
        double ay;
        double bx;
        double by;

        if (axis == Axis.HORIZONTAL) {
            ax = leadingSpring.position();
            ay = crossCenter;
            bx = trailingSpring.position();
            by = crossCenter;
        } else {
            ax = crossCenter;
            ay = leadingSpring.position();
            bx = crossCenter;
            by = trailingSpring.position();
        }

        double halfRadiusSq = 0.5 * radius * radius;
        double dax = x - ax;
        double day = y - ay;
        double dbx = x - bx;
        double dby = y - by;

        double termA = halfRadiusSq / (dax * dax + day * day + SINGULARITY_EPSILON);
        double termB = halfRadiusSq / (dbx * dbx + dby * dby + SINGULARITY_EPSILON);
        return termA + termB;
    }

    /**
     * Returns true when (x, y) lies on or inside the metaball iso-surface F(x, y) >= isoThreshold.
     */
    public boolean isInsideIsoSurface(double x, double y) {
        return evaluateField(x, y) >= isoThreshold;
    }
}
