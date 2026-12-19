package com.agrelius.placementeval.interfaces;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import com.agrelius.placementeval.io.ReportExportBundle;

/**
 * Narrow export seam implemented by PDF, HTML, and CSV report generators.
 * Demonstrates Java default, static, and private interface methods.
 */
public interface ReportExporter {

    String formatName();

    String fileExtension();

    void export(ReportExportBundle bundle, File outputFile) throws IOException;

    default String suggestFileName(ReportExportBundle bundle) {
        Objects.requireNonNull(bundle, "bundle must not be null");
        String rollSlug = sanitizeSlug(bundle.candidate().rollNumber());
        return "meridian-" + rollSlug + "-readiness-report." + fileExtension();
    }

    default void validateExportRequest(ReportExportBundle bundle, File outputFile) throws IOException {
        Objects.requireNonNull(bundle, "bundle must not be null");
        Objects.requireNonNull(outputFile, "outputFile must not be null");
        File parent = outputFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("Unable to create export directory: " + parent);
        }
    }

    static String formatScore(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static String escapeCsvField(String raw) {
        if (raw == null) {
            return "\"\"";
        }
        String escaped = raw.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    static String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            switch (ch) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&#39;");
                    break;
                default:
                    sb.append(ch);
                    break;
            }
        }
        return sb.toString();
    }

    private static String sanitizeSlug(String raw) {
        if (raw == null || raw.isBlank()) {
            return "candidate";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char ch = Character.toLowerCase(raw.charAt(i));
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch);
            } else if (ch == '-' || ch == '_' || ch == ' ') {
                sb.append('-');
            }
        }
        return sb.isEmpty() ? "candidate" : sb.toString();
    }
}
