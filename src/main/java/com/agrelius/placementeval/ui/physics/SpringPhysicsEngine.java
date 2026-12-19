package com.agrelius.placementeval.ui.physics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;

/**
 * Fixed-substep RK4 damped harmonic oscillator physics engine with AnimationTimer integration
 * and deterministic headless step(dt) execution for unit testing.
 */
public final class SpringPhysicsEngine {

    /**
     * Listener notified when a spring channel advances to a new position.
     */
    public interface SpringListener {
        void onPositionChanged(double position);
    }

    /**
     * Spring physical parameters: stiffness (k), damping (c), and mass (m).
     */
    public static final class SpringConfig {
        private final double stiffness;
        private final double damping;
        private final double mass;

        public SpringConfig(double stiffness, double damping, double mass) {
            if (!Double.isFinite(stiffness) || stiffness <= 0.0) {
                throw new IllegalArgumentException("stiffness must be finite and > 0, got: " + stiffness);
            }
            if (!Double.isFinite(damping) || damping < 0.0) {
                throw new IllegalArgumentException("damping must be finite and >= 0, got: " + damping);
            }
            if (!Double.isFinite(mass) || mass <= 0.0) {
                throw new IllegalArgumentException("mass must be finite and > 0, got: " + mass);
            }
            this.stiffness = stiffness;
            this.damping = damping;
            this.mass = mass;
        }

        public double stiffness() {
            return stiffness;
        }

        public double damping() {
            return damping;
        }

        public double mass() {
            return mass;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof SpringConfig)) {
                return false;
            }
            SpringConfig that = (SpringConfig) other;
            return Double.compare(stiffness, that.stiffness) == 0
                    && Double.compare(damping, that.damping) == 0
                    && Double.compare(mass, that.mass) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(stiffness, damping, mass);
        }

        @Override
        public String toString() {
            return "SpringConfig[stiffness=" + stiffness + ", damping=" + damping + ", mass=" + mass + "]";
        }
    }

    public static final SpringConfig SPRING_BOUNCY = new SpringConfig(280.0, 20.0, 1.0);
    public static final SpringConfig SPRING_SNAPPY = new SpringConfig(420.0, 38.0, 1.0);
    public static final SpringConfig SPRING_GENTLE = new SpringConfig(160.0, 25.3, 1.0);
    public static final SpringConfig SPRING_GOOEY = new SpringConfig(220.0, 24.0, 1.0);

    private static final double FIXED_SUBSTEP_SECONDS = 1.0 / 240.0;
    private static final double MAX_STEP_WINDOW_SECONDS = 2.5;
    private static final double MAX_FRAME_DELTA_SECONDS = 0.05;
    private static final double SETTLE_EPSILON = 1e-4;

    private final List<SpringChannel> channels = new ArrayList<>();
    private boolean reducedMotion = false;
    private boolean autoStopWhenSettled = false;
    private boolean running = false;
    private Runnable onFrameCallback;
    private AnimationTimer timer;
    private long lastFrameNanos = -1L;

    /**
     * Creates and registers a spring channel initialized at {@code initialValue}.
     */
    public SpringChannel createChannel(double initialValue, SpringConfig config) {
        return createChannel(initialValue, config, null);
    }

    /**
     * Creates and registers a spring channel with an optional per-step position listener.
     */
    public SpringChannel createChannel(double initialValue, SpringConfig config, SpringListener listener) {
        SpringChannel channel = new SpringChannel(initialValue, config, listener);
        synchronized (channels) {
            channels.add(channel);
        }
        return channel;
    }

    public void removeChannel(SpringChannel channel) {
        if (channel != null) {
            synchronized (channels) {
                channels.remove(channel);
            }
        }
    }

    public synchronized void setOnFrame(Runnable onFrameCallback) {
        this.onFrameCallback = onFrameCallback;
    }

    public synchronized boolean isReducedMotion() {
        return reducedMotion;
    }

    public synchronized void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
        if (reducedMotion) {
            for (SpringChannel channel : snapshotChannels()) {
                channel.snapTo(channel.target());
            }
        }
    }

    public synchronized void setAutoStopWhenSettled(boolean autoStopWhenSettled) {
        this.autoStopWhenSettled = autoStopWhenSettled;
    }

    public synchronized boolean isRunning() {
        return running;
    }

    /**
     * Starts the JavaFX AnimationTimer loop when running inside a live JavaFX runtime.
     */
    public synchronized void start() {
        if (running || !Platform.isFxApplicationThread()) {
            return;
        }
        if (timer == null) {
            timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (lastFrameNanos < 0L) {
                        lastFrameNanos = now;
                        return;
                    }
                    double dt = (now - lastFrameNanos) * 1e-9;
                    lastFrameNanos = now;
                    step(Math.min(dt, MAX_FRAME_DELTA_SECONDS));
                    Runnable callback;
                    boolean shouldAutoStop;
                    synchronized (SpringPhysicsEngine.this) {
                        callback = onFrameCallback;
                        shouldAutoStop = autoStopWhenSettled;
                    }
                    if (callback != null) {
                        callback.run();
                    }
                    if (shouldAutoStop && allSettled()) {
                        stop();
                    }
                }
            };
        }
        lastFrameNanos = -1L;
        running = true;
        timer.start();
    }

    /**
     * Stops the JavaFX AnimationTimer loop.
     */
    public synchronized void stop() {
        running = false;
        lastFrameNanos = -1L;
        if (timer != null && Platform.isFxApplicationThread()) {
            timer.stop();
        }
    }

    /**
     * Advances all registered channels deterministically by {@code dtSeconds} using fixed-substep RK4.
     */
    public void step(double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds <= 0.0) {
            return;
        }
        boolean snapOnly = isReducedMotion();
        List<SpringChannel> snapshot = snapshotChannels();
        if (snapOnly) {
            for (SpringChannel channel : snapshot) {
                if (!channel.isSettled()) {
                    channel.snapTo(channel.target());
                }
            }
            return;
        }
        double clampedTotal = Math.min(dtSeconds, MAX_STEP_WINDOW_SECONDS);
        for (SpringChannel channel : snapshot) {
            channel.step(clampedTotal);
        }
    }

    /**
     * Returns true when every registered channel has converged to its target.
     */
    public boolean allSettled() {
        for (SpringChannel channel : snapshotChannels()) {
            if (!channel.isSettled()) {
                return false;
            }
        }
        return true;
    }

    private List<SpringChannel> snapshotChannels() {
        synchronized (channels) {
            return new ArrayList<>(channels);
        }
    }

    /**
     * Single 1D spring channel integrated via 4th-order Runge-Kutta fixed substeps.
     */
    public final class SpringChannel {
        private double position;
        private double velocity;
        private double target;
        private SpringConfig config;
        private boolean settled;
        private final SpringListener listener;

        private SpringChannel(double initialValue, SpringConfig config, SpringListener listener) {
            if (!Double.isFinite(initialValue)) {
                throw new IllegalArgumentException("initialValue must be finite, got: " + initialValue);
            }
            if (config == null) {
                throw new IllegalArgumentException("SpringConfig must not be null");
            }
            this.position = initialValue;
            this.target = initialValue;
            this.velocity = 0.0;
            this.config = config;
            this.settled = true;
            this.listener = listener;
        }

        public double position() {
            return position;
        }

        public double velocity() {
            return velocity;
        }

        public double target() {
            return target;
        }

        public SpringConfig config() {
            return config;
        }

        public boolean isSettled() {
            return settled;
        }

        public void setConfig(SpringConfig config) {
            if (config == null) {
                throw new IllegalArgumentException("SpringConfig must not be null");
            }
            this.config = config;
        }

        public void setTarget(double target) {
            if (!Double.isFinite(target)) {
                throw new IllegalArgumentException("target must be finite, got: " + target);
            }
            this.target = target;
            if (isReducedMotion()) {
                snapTo(target);
                return;
            }
            if (Math.abs(position - target) >= SETTLE_EPSILON || Math.abs(velocity) >= SETTLE_EPSILON) {
                this.settled = false;
            }
        }

        public void snapTo(double value) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("value must be finite, got: " + value);
            }
            this.position = value;
            this.target = value;
            this.velocity = 0.0;
            this.settled = true;
            notifyListener();
        }

        public void impulse(double deltaVelocity) {
            if (!Double.isFinite(deltaVelocity)) {
                return;
            }
            this.velocity += deltaVelocity;
            this.settled = false;
        }

        private void step(double totalSeconds) {
            if (settled) {
                return;
            }
            double remaining = totalSeconds;
            while (remaining > 1e-9) {
                double h = Math.min(FIXED_SUBSTEP_SECONDS, remaining);
                integrateRk4Substep(h);
                remaining -= h;
                if (settled) {
                    break;
                }
            }
            notifyListener();
        }

        private void integrateRk4Substep(double h) {
            double k = config.stiffness();
            double c = config.damping();
            double m = config.mass();

            double x = position;
            double v = velocity;

            double k1x = v;
            double k1v = acceleration(x, v, target, k, c, m);

            double x2 = x + 0.5 * h * k1x;
            double v2 = v + 0.5 * h * k1v;
            double k2x = v2;
            double k2v = acceleration(x2, v2, target, k, c, m);

            double x3 = x + 0.5 * h * k2x;
            double v3 = v + 0.5 * h * k2v;
            double k3x = v3;
            double k3v = acceleration(x3, v3, target, k, c, m);

            double x4 = x + h * k3x;
            double v4 = v + h * k3v;
            double k4x = v4;
            double k4v = acceleration(x4, v4, target, k, c, m);

            double nextX = x + (h / 6.0) * (k1x + 2.0 * k2x + 2.0 * k3x + k4x);
            double nextV = v + (h / 6.0) * (k1v + 2.0 * k2v + 2.0 * k3v + k4v);

            if (!Double.isFinite(nextX) || !Double.isFinite(nextV)) {
                position = target;
                velocity = 0.0;
                settled = true;
                return;
            }

            if (Math.abs(nextX - target) < SETTLE_EPSILON && Math.abs(nextV) < SETTLE_EPSILON) {
                position = target;
                velocity = 0.0;
                settled = true;
            } else {
                position = nextX;
                velocity = nextV;
            }
        }

        private static double acceleration(double x, double v, double target, double k, double c, double m) {
            return (-k * (x - target) - c * v) / m;
        }

        private void notifyListener() {
            if (listener != null) {
                listener.onPositionChanged(position);
            }
        }
    }
}
