package com.agrelius.placementeval.ui.components;

import com.agrelius.placementeval.ui.theme.FontRegistry;
import com.agrelius.placementeval.ui.theme.ObsidianCopperTokens;
import com.agrelius.placementeval.ui.theme.VectorIcons;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.FontWeight;
import javafx.util.StringConverter;

/**
 * Shared JavaFX layout, TableColumn, converter, and button helpers used across views
 * to eliminate duplicated UI construction boilerplate while preserving Obsidian Copper styling.
 */
public final class UiFactory {

    public interface ValueExtractor<T> {
        String extract(T value);
    }

    private UiFactory() {
    }

    public static <T> StringConverter<T> displayConverter(final ValueExtractor<T> labeler) {
        return new StringConverter<T>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : labeler.extract(value);
            }

            @Override
            public T fromString(String s) {
                return null;
            }
        };
    }

    public static <T> TableColumn<T, String> column(String title, final ValueExtractor<T> mapper, double prefWidth) {
        return column(title, mapper, prefWidth, -1.0);
    }

    public static <T> TableColumn<T, String> column(
            String title,
            final ValueExtractor<T> mapper,
            double prefWidth,
            double minWidth
    ) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setPrefWidth(prefWidth);
        if (minWidth > 0.0) {
            col.setMinWidth(minWidth);
        }
        col.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue() == null ? "" : mapper.extract(data.getValue())));
        return col;
    }

    public static VBox labeled(String caption, Node field) {
        Label lbl = new Label(caption);
        lbl.setFont(FontRegistry.ui(11.5, FontWeight.SEMI_BOLD));
        lbl.setTextFill(ObsidianCopperTokens.color(ObsidianCopperTokens.TEXT_STONE));
        return new VBox(3, lbl, field);
    }

    public static HBox equalWidthRow(double spacing, Node left, Node right) {
        HBox row = new HBox(spacing, left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        return row;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static ScrollPane sideEditorScroll(Node content, double prefWidth, double minWidth) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(prefWidth);
        scroll.setMinWidth(minWidth);
        return scroll;
    }

    public static TactileCopperButton actionButton(String text, VectorIcons.IconId icon, TactileCopperButton.Variant variant) {
        TactileCopperButton btn = new TactileCopperButton(text, icon, variant);
        btn.setMinWidth(Region.USE_PREF_SIZE);
        return btn;
    }

    public static Label displayTitle(String text, double size) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("display-title");
        lbl.setFont(FontRegistry.display(size, FontWeight.BOLD));
        return lbl;
    }

    public static Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("ui-muted");
        return lbl;
    }

    public static <T> void configureCombo(ComboBox<T> combo, ValueExtractor<T> labeler) {
        combo.setConverter(displayConverter(labeler));
        combo.setMaxWidth(Double.MAX_VALUE);
    }

    public static String formatEnumName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String[] parts = raw.toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    public static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
