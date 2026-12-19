package com.agrelius.placementeval.ui.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.ui.FxToolkitSupport;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import org.junit.jupiter.api.Test;

class ObsidianCopperThemeTest {

    @Test
    void tokensMatchExactObsidianCopperPalette() {
        assertEquals("#070709", ObsidianCopperTokens.BG_VOID);
        assertEquals("#0E0E12", ObsidianCopperTokens.BG_ELEVATED);
        assertEquals("#15151B", ObsidianCopperTokens.SURFACE_CARD);
        assertEquals("#1D1C24", ObsidianCopperTokens.SURFACE_ELEVATED);

        assertEquals("#D98A4E", ObsidianCopperTokens.COPPER_PRIMARY);
        assertEquals("#F0B07B", ObsidianCopperTokens.COPPER_HIGHLIGHT);
        assertEquals("#8E5327", ObsidianCopperTokens.PATINA_BRONZE);

        assertEquals("#F4EFE6", ObsidianCopperTokens.TEXT_IVORY);
        assertEquals("#A8A095", ObsidianCopperTokens.TEXT_STONE);

        assertEquals("#3DD68C", ObsidianCopperTokens.EMERALD_SAFE);
        assertEquals("#F2B84B", ObsidianCopperTokens.AMBER_WARN);
        assertEquals("#FF5D73", ObsidianCopperTokens.CRIMSON_ALERT);

        assertEquals(Color.web("#D98A4E"), ObsidianCopperTokens.color(ObsidianCopperTokens.COPPER_PRIMARY));
        assertEquals(0xFFD98A4E, ObsidianCopperTokens.argb(ObsidianCopperTokens.COPPER_PRIMARY));
        assertEquals("timer-normal", ObsidianCopperTokens.urgencyCssClass(301));
        assertEquals("timer-warning", ObsidianCopperTokens.urgencyCssClass(300));
        assertEquals("timer-warning", ObsidianCopperTokens.urgencyCssClass(61));
        assertEquals("timer-critical", ObsidianCopperTokens.urgencyCssClass(60));
        assertEquals("timer-critical", ObsidianCopperTokens.urgencyCssClass(0));
    }

    @Test
    void concentricRadiusEnforcesNonNegativeInnerInvariant() {
        assertEquals(12.0, ConcentricRadius.inner(20.0, 8.0), 1e-9);
        assertEquals(0.0, ConcentricRadius.inner(8.0, 12.0), 1e-9);
        assertEquals(0.0, ConcentricRadius.inner(0.0, 4.0), 1e-9);
        assertEquals(4.0, ConcentricRadius.nested(24.0, 12.0, 8.0), 1e-9);
        assertEquals(0.0, ConcentricRadius.nested(16.0, 10.0, 10.0), 1e-9);
        assertEquals(20.0, ConcentricRadius.outer(12.0, 8.0), 1e-9);

        assertThrows(IllegalArgumentException.class, () -> ConcentricRadius.inner(-1.0, 4.0));
        assertThrows(IllegalArgumentException.class, () -> ConcentricRadius.inner(10.0, -2.0));
        assertThrows(IllegalArgumentException.class, () -> ConcentricRadius.inner(Double.NaN, 4.0));
        assertThrows(IllegalArgumentException.class, () -> ConcentricRadius.inner(10.0, Double.POSITIVE_INFINITY));
    }

    @Test
    void fontRegistryVerifiesAndLoadsAllBundledTtfResources() {
        List<String> loaded = FontRegistry.loadAll();
        assertEquals(11, loaded.size());
        assertTrue(loaded.contains("/fonts/fraunces_regular.ttf"));
        assertTrue(loaded.contains("/fonts/manrope_regular.ttf"));
        assertTrue(loaded.contains("/fonts/JetBrainsMono-Regular.ttf"));
        assertNotNull(FontRegistry.stylesheetUrl());
        assertNotNull(FontRegistry.display(22.0));
        assertNotNull(FontRegistry.ui(14.0));
        assertNotNull(FontRegistry.mono(13.0));

        FxToolkitSupport.ensureStarted();
        Font displayBold = FontRegistry.display(26.0, FontWeight.BOLD);
        Font displaySemiBold = FontRegistry.display(18.0, FontWeight.SEMI_BOLD);
        Font uiSemiBold = FontRegistry.ui(13.0, FontWeight.SEMI_BOLD);
        assertTrue(displayBold.getFamily().contains("Fraunces"), "Expected Fraunces family, got: " + displayBold.getFamily());
        assertTrue(displaySemiBold.getFamily().contains("Fraunces"), "Expected Fraunces family, got: " + displaySemiBold.getFamily());
        assertEquals("Manrope SemiBold", uiSemiBold.getFamily());
    }

    @Test
    void vectorIconsProvideValidSvgPathsWithoutUnicodeEmojis() {
        for (VectorIcons.IconId id : VectorIcons.IconId.values()) {
            SVGPath path = VectorIcons.path(id);
            assertNotNull(path, "Missing SVGPath for " + id);
            String d = path.getContent();
            assertNotNull(d);
            assertFalse(d.isBlank(), "Empty SVGPath data for " + id);
            for (int i = 0; i < d.length(); i++) {
                assertTrue(d.charAt(i) <= 0x2600, "Unexpected symbol/emoji in SVGPath for " + id);
            }

            Node iconNode = VectorIcons.icon(id, 18.0, ObsidianCopperTokens.COPPER_PRIMARY);
            assertNotNull(iconNode);
        }
        assertNotNull(VectorIcons.path(VectorIcons.IconId.DASHBOARD));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.QUIZ));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.REVIEW));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.COMPANIES));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.PORTFOLIO));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.LEADERBOARD));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.ADMIN));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.EXPORT));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.LOCK));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.CHECK));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.WARN));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.ALERT));
        assertNotNull(VectorIcons.path(VectorIcons.IconId.FLAG));
    }

    @Test
    void obsidianCopperCssContainsRequiredClassesAndNoEmDashes() throws Exception {
        try (InputStream in = ObsidianCopperThemeTest.class.getResourceAsStream("/styles/obsidian-copper.css")) {
            assertNotNull(in, "obsidian-copper.css resource missing");
            String css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(css.contains("\u2014"), "CSS must not contain em-dashes");
            assertFalse(css.contains("linear-gradient"), "CSS must not contain linear-gradient");
            assertFalse(css.contains("radial-gradient"), "CSS must not contain radial-gradient");
            assertTrue(css.contains(".timer-normal"));
            assertTrue(css.contains(".timer-warning"));
            assertTrue(css.contains(".timer-critical"));
            assertTrue(css.contains(".glass-panel"));
            assertTrue(css.contains(".table-view"));
            assertTrue(css.contains(".scroll-pane"));
            assertTrue(css.contains(".text-field"));
            assertTrue(css.contains(".copper-button"));
            assertTrue(css.contains("Fraunces 72pt NonWonky"));
            assertTrue(css.contains(".compact-field"));
            assertTrue(css.contains("#070709"));
            assertTrue(css.contains("#D98A4E"));
            assertTrue(css.contains("#F4EFE6"));
        }
    }
}
