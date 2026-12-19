package com.agrelius.placementeval.ui.components;

import com.agrelius.placementeval.ui.physics.SpringPhysicsEngine;
import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.FontWeight;

/**
 * Tactile Obsidian Copper button driven by RK4 spring physics (press scale 0.97, hover 1.015, rest 1.0).
 */
public class TactileCopperButton extends Button {

    public enum Variant {
        PRIMARY_COPPER,
        SECONDARY_GLASS,
        GHOST,
        DANGER
    }

    private static final double SCALE_REST = 1.0;
    private static final double SCALE_HOVER = 1.015;
    private static final double SCALE_PRESS = 0.97;

    private final SpringPhysicsEngine engine = new SpringPhysicsEngine();
    private final SpringPhysicsEngine.SpringChannel scaleChannel;
    private Variant variant;
    private boolean hovered = false;
    private boolean pressedDown = false;

    public TactileCopperButton(String text) {
        this(text, null, Variant.PRIMARY_COPPER);
    }

    public TactileCopperButton(String text, VectorIcons.IconId iconId) {
        this(text, iconId, Variant.PRIMARY_COPPER);
    }

    public TactileCopperButton(String text, VectorIcons.IconId iconId, Variant variant) {
        super(text);
        this.variant = variant == null ? Variant.PRIMARY_COPPER : variant;
        setFont(FontRegistry.ui(13.0, FontWeight.BOLD));
        applyVariant(this.variant);

        if (iconId != null) {
            String iconHex = this.variant == Variant.PRIMARY_COPPER
                    ? ObsidianCopperTokens.BG_VOID
                    : (this.variant == Variant.DANGER ? ObsidianCopperTokens.CRIMSON_ALERT : ObsidianCopperTokens.COPPER_HIGHLIGHT);
            Node glyph = VectorIcons.icon(iconId, 15.0, iconHex);
            setGraphic(glyph);
            setGraphicTextGap(8.0);
        }

        engine.setAutoStopWhenSettled(true);
        this.scaleChannel = engine.createChannel(SCALE_REST, SpringPhysicsEngine.SPRING_SNAPPY, value -> {
            setScaleX(value);
            setScaleY(value);
        });

        addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            hovered = true;
            if (!pressedDown) {
                scaleChannel.setTarget(SCALE_HOVER);
                if (!engine.isReducedMotion()) {
                    engine.start();
                }
            }
        });
        addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            hovered = false;
            if (!pressedDown) {
                scaleChannel.setTarget(SCALE_REST);
                if (!engine.isReducedMotion()) {
                    engine.start();
                }
            }
        });
        addEventHandler(MouseEvent.MOUSE_PRESSED, e -> simulatePress());
        addEventHandler(MouseEvent.MOUSE_RELEASED, e -> simulateRelease());
    }

    public final void applyVariant(Variant variant) {
        this.variant = variant == null ? Variant.PRIMARY_COPPER : variant;
        getStyleClass().removeAll("copper-button", "ghost-button", "danger-button");
        switch (this.variant) {
            case PRIMARY_COPPER:
                getStyleClass().add("copper-button");
                break;
            case GHOST:
                getStyleClass().add("ghost-button");
                break;
            case DANGER:
                getStyleClass().add("danger-button");
                break;
            case SECONDARY_GLASS:
            default:
                // Uses base .button Obsidian Copper glass styling
                break;
        }
    }

    public void simulatePress() {
        pressedDown = true;
        scaleChannel.setTarget(SCALE_PRESS);
        if (!engine.isReducedMotion()) {
            engine.start();
        }
    }

    public void simulateRelease() {
        pressedDown = false;
        scaleChannel.setTarget(hovered ? SCALE_HOVER : SCALE_REST);
        if (!engine.isReducedMotion()) {
            engine.start();
        }
    }

    public void setReducedMotion(boolean reducedMotion) {
        engine.setReducedMotion(reducedMotion);
    }

    public void startPhysics() {
        engine.start();
    }

    public void stepPhysics(double dtSeconds) {
        engine.step(dtSeconds);
    }

    public void dispose() {
        engine.stop();
    }
}
