package com.agrelius.placementeval.ui.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SpringPhysicsEngineTest {

    @Test
    void allSpringPresetsConvergeSmoothlyToTarget() {
        List<SpringPhysicsEngine.SpringConfig> presets = List.of(
                SpringPhysicsEngine.SPRING_BOUNCY,
                SpringPhysicsEngine.SPRING_SNAPPY,
                SpringPhysicsEngine.SPRING_GENTLE,
                SpringPhysicsEngine.SPRING_GOOEY
        );

        for (SpringPhysicsEngine.SpringConfig preset : presets) {
            SpringPhysicsEngine engine = new SpringPhysicsEngine();
            SpringPhysicsEngine.SpringChannel channel = engine.createChannel(0.0, preset);
            channel.setTarget(120.0);

            for (int i = 0; i < 240; i++) {
                engine.step(1.0 / 60.0);
            }

            assertTrue(Double.isFinite(channel.position()));
            assertTrue(Double.isFinite(channel.velocity()));
            assertEquals(120.0, channel.position(), 1e-3, "Preset did not settle: " + preset);
            assertTrue(channel.isSettled());
        }
    }

    @Test
    void bouncyPresetOvershootsWhileGentlePresetStaysMonotonic() {
        SpringPhysicsEngine engine = new SpringPhysicsEngine();
        SpringPhysicsEngine.SpringChannel bouncy = engine.createChannel(0.0, SpringPhysicsEngine.SPRING_BOUNCY);
        SpringPhysicsEngine.SpringChannel gentle = engine.createChannel(0.0, SpringPhysicsEngine.SPRING_GENTLE);
        bouncy.setTarget(100.0);
        gentle.setTarget(100.0);

        double maxBouncy = 0.0;
        double maxGentle = 0.0;
        for (int i = 0; i < 180; i++) {
            engine.step(1.0 / 60.0);
            maxBouncy = Math.max(maxBouncy, bouncy.position());
            maxGentle = Math.max(maxGentle, gentle.position());
        }

        assertTrue(maxBouncy > 102.0, "Expected SPRING_BOUNCY to overshoot target");
        assertTrue(maxGentle <= 100.5, "Expected SPRING_GENTLE to settle without strong overshoot");
    }

    @Test
    void rk4IntegrationRemainsFiniteUnderExtremeDeltaTimes() {
        SpringPhysicsEngine engine = new SpringPhysicsEngine();
        SpringPhysicsEngine.SpringChannel channel = engine.createChannel(10.0, SpringPhysicsEngine.SPRING_SNAPPY);
        channel.setTarget(250.0);

        double[] extremeDeltas = {
                0.0, -0.5, Double.NaN, Double.NEGATIVE_INFINITY,
                1.0, 50.0, 10_000.0, Double.MAX_VALUE, Double.POSITIVE_INFINITY
        };

        for (double dt : extremeDeltas) {
            engine.step(dt);
            assertTrue(Double.isFinite(channel.position()), "Non-finite position after dt=" + dt);
            assertTrue(Double.isFinite(channel.velocity()), "Non-finite velocity after dt=" + dt);
        }

        assertEquals(250.0, channel.position(), 1e-2);
    }

    @Test
    void reducedMotionSnapsImmediatelyToTarget() {
        SpringPhysicsEngine engine = new SpringPhysicsEngine();
        engine.setReducedMotion(true);
        SpringPhysicsEngine.SpringChannel channel = engine.createChannel(0.0, SpringPhysicsEngine.SPRING_BOUNCY);
        channel.setTarget(420.0);
        engine.step(1.0 / 60.0);

        assertEquals(420.0, channel.position(), 1e-9);
        assertEquals(0.0, channel.velocity(), 1e-9);
        assertTrue(channel.isSettled());
    }

    @Test
    void gooeyCapsuleModelTracksTargetsWithAsymmetricStretchAndSymmetricSettledField() {
        GooeyCapsuleModel model = new GooeyCapsuleModel(50.0, 24.0, 18.0, 1.0);
        assertEquals(50.0, model.leadingPosition(), 1e-9);
        assertEquals(50.0, model.trailingPosition(), 1e-9);

        // Moving forward: leading edge pulls ahead of trailing edge
        model.setTargetPosition(200.0);
        for (int i = 0; i < 6; i++) {
            model.step(1.0 / 60.0);
        }
        assertTrue(model.leadingPosition() > model.trailingPosition(),
                "Leading spring should advance faster than trailing gooey spring");

        // Settle completely
        for (int i = 0; i < 240; i++) {
            model.step(1.0 / 60.0);
        }
        assertEquals(200.0, model.leadingPosition(), 1e-3);
        assertEquals(200.0, model.trailingPosition(), 1e-3);
        assertTrue(model.isSettled());

        // Analytic 2D metaball field symmetry around settled center (200, 24)
        double centerField = model.evaluateField(200.0, 24.0);
        assertTrue(centerField >= model.isoThreshold());
        assertTrue(model.isInsideIsoSurface(200.0, 24.0));
        assertFalse(model.isInsideIsoSurface(200.0, 120.0));

        double left = model.evaluateField(192.0, 18.0);
        double right = model.evaluateField(208.0, 18.0);
        double top = model.evaluateField(200.0, 16.0);
        double bottom = model.evaluateField(200.0, 32.0);
        assertEquals(left, right, 1e-9);
        assertEquals(top, bottom, 1e-9);
    }
}
