package com.agrelius.placementeval.domain;

import java.util.Locale;

/**
 * Character-level string normalization and fuzzy matching utility for Fill-in-the-Blank grading.
 * Uses explicit String charAt, getChars, substring, equalsIgnoreCase, compareTo, and StringBuilder APIs.
 */
public final class StringNormalizer {

    private StringNormalizer() {
    }

    /**
     * Trims leading/trailing whitespace, collapses internal whitespace runs, and removes
     * outer punctuation while converting to lowercase.
     */
    public static String normalize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        int start = 0;
        int end = input.length();
        while (start < end && isTrimChar(input.charAt(start))) {
            start++;
        }
        while (end > start && isTrimChar(input.charAt(end - 1))) {
            end--;
        }
        if (start >= end) {
            return "";
        }

        String slice = input.substring(start, end);
        char[] chars = extractChars(slice);
        StringBuilder sb = new StringBuilder(chars.length);
        boolean previousWasSpace = false;

        for (char ch : chars) {
            if (Character.isWhitespace(ch)) {
                if (!previousWasSpace) {
                    sb.append(' ');
                    previousWasSpace = true;
                }
            } else if (!isPunctuationSeparator(ch)) {
                sb.append(Character.toLowerCase(ch));
                previousWasSpace = false;
            }
        }
        return sb.toString().trim();
    }

    /**
     * Copies characters of the input string into a 1D char array via String.getChars.
     */
    public static char[] extractChars(String input) {
        if (input == null || input.isEmpty()) {
            return new char[0];
        }
        char[] buffer = new char[input.length()];
        input.getChars(0, input.length(), buffer, 0);
        return buffer;
    }

    /**
     * Compares two strings lexicographically after normalization.
     */
    public static int compareNormalized(String left, String right) {
        return normalize(left).compareTo(normalize(right));
    }

    /**
     * Evaluates whether a candidate answer matches an accepted answer or pipe-delimited variant.
     */
    public static boolean matches(String candidateAnswer, String acceptedAnswers) {
        String normalizedCandidate = normalize(candidateAnswer);
        if (normalizedCandidate.isEmpty() || acceptedAnswers == null || acceptedAnswers.isBlank()) {
            return false;
        }

        int cursor = 0;
        while (cursor <= acceptedAnswers.length()) {
            int pipeIdx = acceptedAnswers.indexOf('|', cursor);
            String variant = (pipeIdx < 0)
                    ? acceptedAnswers.substring(cursor)
                    : acceptedAnswers.substring(cursor, pipeIdx);
            if (matchesSingleVariant(normalizedCandidate, variant)) {
                return true;
            }
            if (pipeIdx < 0) {
                break;
            }
            cursor = pipeIdx + 1;
        }
        return false;
    }

    private static boolean matchesSingleVariant(String normalizedCandidate, String variant) {
        String normalizedAccepted = normalize(variant);
        if (normalizedAccepted.isEmpty()) {
            return false;
        }
        if (normalizedCandidate.equalsIgnoreCase(normalizedAccepted)) {
            return true;
        }
        String compactCandidate = stripSeparators(normalizedCandidate);
        String compactAccepted = stripSeparators(normalizedAccepted);
        return !compactAccepted.isEmpty() && compactCandidate.equalsIgnoreCase(compactAccepted);
    }

    private static String stripSeparators(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isLetterOrDigit(ch)) {
                sb.append(Character.toLowerCase(ch));
            }
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean isTrimChar(char ch) {
        return Character.isWhitespace(ch) || isPunctuationSeparator(ch);
    }

    private static boolean isPunctuationSeparator(char ch) {
        return ch == '.' || ch == ',' || ch == ';' || ch == ':' || ch == '!' || ch == '?'
                || ch == '\'' || ch == '"' || ch == '`';
    }
}
