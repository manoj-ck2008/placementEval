package com.agrelius.placementeval.ui.theme;

import javafx.scene.paint.Color;

/**
 * Canonical Obsidian Copper Atelier color, typography, radius, and urgency tokens.
 */
public final class ObsidianCopperTokens {

    public static final String BG_VOID = "#070709";
    public static final String BG_ELEVATED = "#0E0E12";
    public static final String SURFACE_CARD = "#15151B";
    public static final String SURFACE_ELEVATED = "#1D1C24";

    public static final String COPPER_PRIMARY = "#D98A4E";
    public static final String COPPER_HIGHLIGHT = "#F0B07B";
    public static final String PATINA_BRONZE = "#8E5327";

    public static final String TEXT_IVORY = "#F4EFE6";
    public static final String TEXT_STONE = "#A8A095";

    public static final String EMERALD_SAFE = "#3DD68C";
    public static final String AMBER_WARN = "#F2B84B";
    public static final String CRIMSON_ALERT = "#FF5D73";

    public static final int ARGB_BG_VOID = argb(BG_VOID);
    public static final int ARGB_BG_ELEVATED = argb(BG_ELEVATED);
    public static final int ARGB_SURFACE_CARD = argb(SURFACE_CARD);
    public static final int ARGB_SURFACE_ELEVATED = argb(SURFACE_ELEVATED);
    public static final int ARGB_COPPER_PRIMARY = argb(COPPER_PRIMARY);
    public static final int ARGB_COPPER_HIGHLIGHT = argb(COPPER_HIGHLIGHT);
    public static final int ARGB_PATINA_BRONZE = argb(PATINA_BRONZE);
    public static final int ARGB_TEXT_IVORY = argb(TEXT_IVORY);
    public static final int ARGB_TEXT_STONE = argb(TEXT_STONE);
    public static final int ARGB_EMERALD_SAFE = argb(EMERALD_SAFE);
    public static final int ARGB_AMBER_WARN = argb(AMBER_WARN);
    public static final int ARGB_CRIMSON_ALERT = argb(CRIMSON_ALERT);

    public static final String FONT_DISPLAY = "Fraunces";
    public static final String FONT_UI = "Manrope";
    public static final String FONT_MONO = "JetBrains Mono";

    public static final double RADIUS_SHELL = 20.0;
    public static final double RADIUS_CARD = 16.0;
    public static final double RADIUS_CONTROL = 10.0;
    public static final double PADDING_STANDARD = 12.0;

    public static final int WARNING_THRESHOLD_SECONDS = 300;
    public static final int CRITICAL_THRESHOLD_SECONDS = 60;

    public static final String TIMER_NORMAL_CLASS = "timer-normal";
    public static final String TIMER_WARNING_CLASS = "timer-warning";
    public static final String TIMER_CRITICAL_CLASS = "timer-critical";

    private ObsidianCopperTokens() {
    }

    /**
     * Parses a #RRGGBB hex literal into an opaque JavaFX Color.
     */
    public static Color color(String hex) {
        return Color.web(hex);
    }

    /**
     * Parses a #RRGGBB hex literal with opacity in [0.0, 1.0].
     */
    public static Color color(String hex, double alpha) {
        double clamped = Math.max(0.0, Math.min(1.0, alpha));
        return Color.web(hex, clamped);
    }

    /**
     * Parses a #RRGGBB hex literal into a packed 32-bit opaque ARGB integer.
     */
    public static int argb(String hex) {
        if (hex == null || hex.length() != 7 || hex.charAt(0) != '#') {
            throw new IllegalArgumentException("Expected #RRGGBB hex string, got: " + hex);
        }
        int rgb = Integer.parseInt(hex.substring(1), 16);
        return 0xFF000000 | rgb;
    }

    /**
     * Packs an opaque ARGB base color into premultiplied ARGB with the given opacity.
     */
    public static int premultipliedArgb(int opaqueArgb, double alpha) {
        double clamped = Math.max(0.0, Math.min(1.0, alpha));
        int a = (int) Math.round(clamped * 255.0);
        int r = (int) Math.round(((opaqueArgb >>> 16) & 0xFF) * clamped);
        int g = (int) Math.round(((opaqueArgb >>> 8) & 0xFF) * clamped);
        int b = (int) Math.round((opaqueArgb & 0xFF) * clamped);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Maps remaining assessment seconds to the CSS urgency class for ProgressBar styling.
     */
    public static String urgencyCssClass(int remainingSeconds) {
        if (remainingSeconds <= CRITICAL_THRESHOLD_SECONDS) {
            return TIMER_CRITICAL_CLASS;
        }
        if (remainingSeconds <= WARNING_THRESHOLD_SECONDS) {
            return TIMER_WARNING_CLASS;
        }
        return TIMER_NORMAL_CLASS;
    }

    /**
     * Maps remaining assessment seconds to the matching Obsidian Copper semantic color hex.
     */
    public static String urgencyHex(int remainingSeconds) {
        if (remainingSeconds <= CRITICAL_THRESHOLD_SECONDS) {
            return CRIMSON_ALERT;
        }
        if (remainingSeconds <= WARNING_THRESHOLD_SECONDS) {
            return AMBER_WARN;
        }
        return EMERALD_SAFE;
    }
}
