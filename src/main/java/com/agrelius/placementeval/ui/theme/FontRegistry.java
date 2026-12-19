package com.agrelius.placementeval.ui.theme;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Loads bundled SIL-OFL Fraunces, Manrope, and JetBrains Mono font faces and exposes CSS stylesheet URLs.
 */
public final class FontRegistry {

    private static final List<String> FONT_RESOURCES = Collections.unmodifiableList(Arrays.asList(
            "/fonts/fraunces_light.ttf",
            "/fonts/fraunces_regular.ttf",
            "/fonts/fraunces_semibold.ttf",
            "/fonts/fraunces_bold.ttf",
            "/fonts/manrope_light.ttf",
            "/fonts/manrope_regular.ttf",
            "/fonts/manrope_medium.ttf",
            "/fonts/manrope_semibold.ttf",
            "/fonts/manrope_bold.ttf",
            "/fonts/JetBrainsMono-Regular.ttf",
            "/fonts/JetBrainsMono-Bold.ttf"
    ));

    private static final String STYLESHEET_PATH = "/styles/obsidian-copper.css";
    private static boolean loaded = false;

    private FontRegistry() {
    }

    /**
     * Verifies and loads all bundled TTF resources into JavaFX Font registry (idempotent and headless-safe).
     */
    public static synchronized List<String> loadAll() {
        if (!loaded) {
            for (String resourcePath : FONT_RESOURCES) {
                try (InputStream stream = FontRegistry.class.getResourceAsStream(resourcePath)) {
                    if (stream == null) {
                        throw new IllegalStateException("Missing bundled font resource: " + resourcePath);
                    }
                    Font.loadFont(stream, 14.0);
                } catch (IOException e) {
                    throw new IllegalStateException("Failed to read bundled font resource: " + resourcePath, e);
                }
            }
            loaded = true;
        }
        return FONT_RESOURCES;
    }

    /**
     * Returns the external URL string for the bundled Obsidian Copper stylesheet.
     */
    public static String stylesheetUrl() {
        URL url = FontRegistry.class.getResource(STYLESHEET_PATH);
        if (url == null) {
            throw new IllegalStateException("Missing stylesheet resource: " + STYLESHEET_PATH);
        }
        return url.toExternalForm();
    }

    public static Font display(double size) {
        return display(size, FontWeight.SEMI_BOLD);
    }

    public static Font display(double size, FontWeight weight) {
        loadAll();
        switch (weight) {
            case THIN:
            case EXTRA_LIGHT:
            case LIGHT:
                return Font.font("Fraunces 72pt Light NonWonky", size);
            case NORMAL:
                return Font.font("Fraunces 72pt NonWonky", FontWeight.NORMAL, size);
            case MEDIUM:
            case SEMI_BOLD:
                return Font.font("Fraunces 72pt SemiBold NonWonky", size);
            case BOLD:
            case EXTRA_BOLD:
            case BLACK:
            default:
                return Font.font("Fraunces 72pt NonWonky", FontWeight.BOLD, size);
        }
    }

    public static Font ui(double size) {
        return ui(size, FontWeight.NORMAL);
    }

    public static Font ui(double size, FontWeight weight) {
        loadAll();
        switch (weight) {
            case THIN:
            case EXTRA_LIGHT:
            case LIGHT:
                return Font.font("Manrope Light", size);
            case NORMAL:
                return Font.font(ObsidianCopperTokens.FONT_UI, FontWeight.NORMAL, size);
            case MEDIUM:
                return Font.font("Manrope Medium", size);
            case SEMI_BOLD:
                return Font.font("Manrope SemiBold", size);
            case BOLD:
            case EXTRA_BOLD:
            case BLACK:
            default:
                return Font.font(ObsidianCopperTokens.FONT_UI, FontWeight.BOLD, size);
        }
    }

    public static Font mono(double size) {
        return mono(size, FontWeight.NORMAL);
    }

    public static Font mono(double size, FontWeight weight) {
        loadAll();
        return Font.font(ObsidianCopperTokens.FONT_MONO, weight, size);
    }
}
