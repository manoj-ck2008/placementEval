package com.agrelius.placementeval.ui.theme;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Crisp 24x24 geometric SVGPath iconography for Meridian Placement Eval (zero Unicode emojis).
 */
public final class VectorIcons {

    public enum IconId {
        DASHBOARD("M3 3h8v8H3zM13 3h8v5h-8zM13 10h8v11h-8zM3 13h8v8H3z"),
        QUIZ("M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2M9 5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2M9 5h6M9 12h6M9 16h4"),
        REVIEW("M11 4a7 7 0 1 0 0 14a7 7 0 0 0 0-14zM20 20l-4-4M8 11l2 2l4-4"),
        COMPANIES("M3 21h18M5 21V7l7-4l7 4v14M9 10h2M13 10h2M9 14h2M13 14h2M10 21v-4h4v4"),
        PORTFOLIO("M3 7h18v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7zM8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M3 12h18"),
        LEADERBOARD("M4 20h16M6 20v-7h3v7M10.5 20V6h3v14M15 20v-10h3v10"),
        ADMIN("M12 3l7 4v5c0 4.5-3 8.2-7 9c-4-0.8-7-4.5-7-9V7l7-4zM12 9v6M9 12h6"),
        EXPORT("M12 3v12M7 10l5 5l5-5M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2"),
        LOCK("M6 11h12v10H6zM8 11V7a4 4 0 0 1 8 0v4M12 15v2"),
        CHECK("M4 12.5l5.2 5.2L20 7"),
        WARN("M12 3L2.5 20h19L12 3zM12 9.5v4.5M12 17h0.01"),
        ALERT("M12 2a10 10 0 1 0 0 20a10 10 0 0 0 0-20zM12 7v6M12 16.5h0.01"),
        FLAG("M5 3v18M5 4h11l-2.5 4L16 12H5"),
        BACK("M15 18l-6-6l6-6"),
        FORWARD("M9 18l6-6l-6-6"),
        TIMER("M12 6v6l4 2.5M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0-18z"),
        HISTORY("M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3 2"),
        FILTER("M4 5h16l-6 7v6l-4 2v-8L4 5z"),
        REFRESH("M20 11a8 8 0 0 0-14.5-4.5L3 9M3 4v5h5M4 13a8 8 0 0 0 14.5 4.5L21 15M21 20v-5h-5"),
        SEARCH("M11 4a7 7 0 1 0 0 14a7 7 0 0 0 0-14zM20 20l-4-4"),
        PLUS("M12 5v14M5 12h14"),
        EDIT("M4 20h4l10.5-10.5a2.1 2.1 0 0 0-3-3L5 17v3zM13.5 6.5l4 4"),
        TRASH("M4 7h16M9 7V4h6v3M7 7l1 13h8l1-13M10 11v6M14 11v6"),
        VERIFIED("M12 2l2.4 2.6L18 4l0.6 3.5L22 9l-1.8 3l1.8 3l-3.4 1.5L18 20l-3.6-0.6L12 22l-2.4-2.6L6 20l-0.6-3.5L2 15l1.8-3L2 9l3.4-1.5L6 4l3.6 0.6L12 2zM9 12l2 2l4-4"),
        USER("M12 4a4 4 0 1 0 0 8a4 4 0 0 0 0-8zM5 20a7 7 0 0 1 14 0"),
        LOGOUT("M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5l-5-5M21 12H9"),
        EYE("M2 12s4-6 10-6s10 6 10 6s-4 6-10 6s-10-6-10-6zM12 9a3 3 0 1 0 0 6a3 3 0 0 0 0-6z"),
        CLOSE("M6 6l12 12M18 6L6 18"),
        INFO("M12 2a10 10 0 1 0 0 20a10 10 0 0 0 0-20zM12 16v-5M12 8h0.01"),
        CODE("M8 8l-5 4l5 4M16 8l5 4l-5 4M13.5 5l-3 14");

        private final String svgPathData;

        IconId(String svgPathData) {
            this.svgPathData = svgPathData;
        }

        public String pathData() {
            return svgPathData;
        }
    }

    private VectorIcons() {
    }

    /**
     * Builds a raw SVGPath configured for clean 24x24 geometric stroke rendering.
     */
    public static SVGPath path(IconId id) {
        if (id == null) {
            throw new IllegalArgumentException("IconId must not be null");
        }
        SVGPath svg = new SVGPath();
        svg.setContent(id.pathData());
        svg.setFill(Color.TRANSPARENT);
        svg.setStroke(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_IVORY));
        svg.setStrokeWidth(1.8);
        svg.setStrokeLineCap(StrokeLineCap.ROUND);
        svg.setStrokeLineJoin(StrokeLineJoin.ROUND);
        svg.getStyleClass().add("vector-icon-path");
        return svg;
    }

    /**
     * Builds a sized icon Node scaled accurately from its 24x24 viewBox using the provided hex color.
     */
    public static Node icon(IconId id, double size, String hexColor) {
        return icon(id, size, ObsidianCopperTokens.color(hexColor));
    }

    /**
     * Builds a sized icon Node scaled accurately from its 24x24 viewBox using the provided JavaFX Color.
     */
    public static Node icon(IconId id, double size, Color strokeColor) {
        double targetSize = Math.max(8.0, size);
        SVGPath svg = path(id);
        svg.setStroke(strokeColor);
        double scale = targetSize / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);

        Group group = new Group(svg);
        StackPane box = new StackPane(group);
        box.setMinSize(targetSize, targetSize);
        box.setPrefSize(targetSize, targetSize);
        box.setMaxSize(targetSize, targetSize);
        box.setPickOnBounds(false);
        box.getStyleClass().add("vector-icon");
        return box;
    }
}
