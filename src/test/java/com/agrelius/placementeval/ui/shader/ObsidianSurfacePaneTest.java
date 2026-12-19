package com.agrelius.placementeval.ui.shader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ObsidianSurfacePaneTest {

    @Test
    void backdropAndSurfacePaneOperateCleanlyHeadlessAndReducedMotion() {
        AmbientObsidianBackdrop backdrop = new AmbientObsidianBackdrop();
        backdrop.setReducedMotion(true);
        backdrop.renderAtTime(1.5);
        assertEquals(1.5, backdrop.currentTimeSeconds(), 1e-9);
        assertTrue(backdrop.isReducedMotion());
        assertTrue(backdrop.getStyle().contains("#070709"));

        RefractiveGlassPane pane = new RefractiveGlassPane(backdrop, 16.0);
        pane.resize(120.0, 80.0);
        pane.renderFrame(60.0, 4.0);
        pane.setReducedMotion(true);
        assertNotNull(pane.contentSlot());
        assertEquals(16.0, pane.getCornerRadius(), 1e-9);
        assertTrue(pane.getStyle().contains("#15151B"));
        assertTrue(pane.getStyle().contains("16.0px"));
        pane.dispose();
    }
}
