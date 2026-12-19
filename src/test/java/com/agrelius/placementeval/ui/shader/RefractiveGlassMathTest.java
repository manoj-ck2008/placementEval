package com.agrelius.placementeval.ui.shader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RefractiveGlassMathTest {

    @Test
    void aspectCorrectedRoundedBoxSdfEvaluatesInteriorBoundaryAndOutside() {
        double width = 320.0;
        double height = 180.0;
        double radius = 20.0;

        double centerSdf = SdfRefractionKernel.roundedBoxSdf(160.0, 90.0, width, height, radius);
        double topEdgeSdf = SdfRefractionKernel.roundedBoxSdf(160.0, 0.0, width, height, radius);
        double leftEdgeSdf = SdfRefractionKernel.roundedBoxSdf(0.0, 90.0, width, height, radius);
        double outsideSdf = SdfRefractionKernel.roundedBoxSdf(-10.0, -10.0, width, height, radius);

        assertTrue(centerSdf < -50.0);
        assertEquals(0.0, topEdgeSdf, 1e-6);
        assertEquals(0.0, leftEdgeSdf, 1e-6);
        assertTrue(outsideSdf > 0.0);

        // Corner arc at distance `radius` from inset corner (radius, radius) lies on SDF = 0
        double cornerOffset = radius * (1.0 - 1.0 / Math.sqrt(2.0));
        double cornerArcSdf = SdfRefractionKernel.roundedBoxSdf(cornerOffset, cornerOffset, width, height, radius);
        assertEquals(0.0, cornerArcSdf, 1e-4);
    }

    @Test
    void precomputedLutComputesUnitInwardNormalsAndConvexMagnification() {
        SdfRefractionKernel.RefractionLut lut = SdfRefractionKernel.buildLut(120, 80, 16.0, 18.0);
        assertEquals(120 * 80, lut.sdf().length);
        assertEquals(120 * 80, lut.normalX().length);
        assertEquals(120 * 80, lut.normalY().length);

        // Top bevel midpoint (x = 60, y = 2): inward normal points down (0, +1)
        int topIdx = 2 * 120 + 60;
        assertEquals(0.0f, lut.normalX()[topIdx], 1e-4f);
        assertEquals(1.0f, lut.normalY()[topIdx], 1e-4f);

        // Left bevel midpoint (x = 2, y = 40): inward normal points right (+1, 0)
        int leftIdx = 40 * 120 + 2;
        assertEquals(1.0f, lut.normalX()[leftIdx], 1e-4f);
        assertEquals(0.0f, lut.normalY()[leftIdx], 1e-4f);

        // Center magnification lies strictly in [0.96, 1.0] and is smaller than rim magnification
        double centerMag = SdfRefractionKernel.convexMagnification(lut.sdf()[40 * 120 + 60], 40.0);
        double rimMag = SdfRefractionKernel.convexMagnification(lut.sdf()[topIdx], 40.0);
        assertTrue(centerMag >= 0.96 && centerMag <= 1.0);
        assertTrue(rimMag >= 0.96 && rimMag <= 1.0);
        assertTrue(centerMag < rimMag);
    }

    @Test
    void snellDispersionOffsetsScaleMonotonicallyAcrossRgbIndices() {
        assertEquals(1.012, SdfRefractionKernel.IOR_RED, 1e-6);
        assertEquals(1.018, SdfRefractionKernel.IOR_GREEN, 1e-6);
        assertEquals(1.024, SdfRefractionKernel.IOR_BLUE, 1e-6);

        double bevelSdf = -4.0;
        double bevelWidth = 18.0;
        double dispR = SdfRefractionKernel.snellOffsetMagnitude(bevelSdf, bevelWidth, SdfRefractionKernel.IOR_RED);
        double dispG = SdfRefractionKernel.snellOffsetMagnitude(bevelSdf, bevelWidth, SdfRefractionKernel.IOR_GREEN);
        double dispB = SdfRefractionKernel.snellOffsetMagnitude(bevelSdf, bevelWidth, SdfRefractionKernel.IOR_BLUE);

        assertTrue(dispR > 0.0);
        assertTrue(dispR < dispG && dispG < dispB, "Expected R < G < B dispersion offset");
        assertEquals(0.0, SdfRefractionKernel.snellOffsetMagnitude(-25.0, bevelWidth, SdfRefractionKernel.IOR_BLUE), 1e-9);
    }

    @Test
    void pointerReactiveFresnelBoostsPointerFacingBevelRim() {
        double nearRim = SdfRefractionKernel.fresnelRim(
                -1.5, 18.0, 0.0, 1.0, 60.0, 2.0, 60.0, 10.0);
        double oppositeRim = SdfRefractionKernel.fresnelRim(
                -1.5, 18.0, 0.0, -1.0, 60.0, 78.0, 60.0, 10.0);
        double flatInterior = SdfRefractionKernel.fresnelRim(
                -30.0, 18.0, 0.0, 1.0, 60.0, 40.0, 60.0, 10.0);

        assertTrue(nearRim >= 0.0 && nearRim <= 1.0);
        assertTrue(oppositeRim >= 0.0 && oppositeRim <= 1.0);
        assertTrue(nearRim > oppositeRim, "Pointer-facing rim should have stronger Fresnel highlight");
        assertEquals(0.0, flatInterior, 1e-9);
    }

    @Test
    void backdropAndRefractiveGlassPaneOperateCleanlyHeadlessAndReducedMotion() {
        AmbientObsidianBackdrop backdrop = new AmbientObsidianBackdrop();
        backdrop.setReducedMotion(true);
        backdrop.renderAtTime(0.0);
        int argb = backdrop.sampleNormalizedArgb(0.5, 0.5);
        assertEquals(0xFF, (argb >>> 24) & 0xFF);
        assertEquals(com.agrelius.placementeval.ui.theme.ObsidianCopperTokens.ARGB_BG_VOID, argb);
        assertEquals(com.agrelius.placementeval.ui.theme.ObsidianCopperTokens.ARGB_BG_VOID,
                backdrop.sampleNormalizedArgb(0.22, 0.24));
        assertEquals(com.agrelius.placementeval.ui.theme.ObsidianCopperTokens.ARGB_BG_VOID,
                backdrop.sampleNormalizedArgb(0.78, 0.72));

        RefractiveGlassPane pane = new RefractiveGlassPane(backdrop, 16.0);
        pane.resize(120.0, 80.0);
        pane.renderFrame(60.0, 4.0);
        assertEquals(120, pane.bufferWidth());
        assertEquals(80, pane.bufferHeight());

        // Outside rounded corner at (0, 0) must remain transparent
        assertEquals(0, pane.pixelAt(0, 0));

        // Center pixel must have non-zero premultiplied ARGB with R, G, B <= alpha and no bright spotlight glow
        int centerPixel = pane.pixelAt(60, 40);
        int centerA = (centerPixel >>> 24) & 0xFF;
        int centerR = (centerPixel >>> 16) & 0xFF;
        int centerG = (centerPixel >>> 8) & 0xFF;
        int centerB = centerPixel & 0xFF;
        assertTrue(centerA > 180);
        assertTrue(centerR <= centerA && centerG <= centerA && centerB <= centerA);

        // Bevel near pointer (60, 4) must stay calm without harsh Fresnel spotlight halo
        int nearPointerPixel = pane.pixelAt(60, 4);
        int nearR = (nearPointerPixel >>> 16) & 0xFF;
        assertTrue(nearR < 45, "Expected calm minimal surface without bright Fresnel glow, got R=" + nearR);

        pane.setReducedMotion(true);
        assertNotNull(pane);
        assertEquals(16.0, pane.getCornerRadius(), 1e-9);
        pane.dispose();
    }
}
