package com.agrelius.placementeval.domain;

import java.util.Locale;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;

/**
 * Character-level URL validator for candidate repository and live demo proof-of-work links.
 */
public final class ProofUrlValidator {

    private static final String HTTPS_PREFIX = "https://";
    private static final String HTTP_PREFIX = "http://";

    private ProofUrlValidator() {
    }

    /**
     * Validates and normalizes a mandatory repository URL.
     */
    public static String validateRepositoryUrl(String rawUrl) throws PortfolioValidationException {
        return validateHttpUrl(rawUrl, "Repository URL");
    }

    /**
     * Validates an optional live demo URL, returning null if blank or null.
     */
    public static String validateOptionalLiveDemoUrl(String rawUrl) throws PortfolioValidationException {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        return validateHttpUrl(rawUrl, "Live Demo URL");
    }

    public static boolean isValidHttpUrl(String rawUrl) {
        try {
            validateHttpUrl(rawUrl, "URL");
            return true;
        } catch (PortfolioValidationException ex) {
            return false;
        }
    }

    /**
     * Checks whether a valid HTTP/HTTPS URL points to a recognized Git hosting domain.
     */
    public static boolean isTrustedGitHost(String rawUrl) {
        if (!isValidHttpUrl(rawUrl)) {
            return false;
        }
        String host = extractHost(rawUrl.trim()).toLowerCase(Locale.ROOT);
        return host.equals("github.com")
                || host.equals("gitlab.com")
                || host.equals("bitbucket.org")
                || host.equals("codeberg.org")
                || host.endsWith(".github.com");
    }

    private static String validateHttpUrl(String rawUrl, String fieldLabel) throws PortfolioValidationException {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new PortfolioValidationException(fieldLabel + " is required.");
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() < 11) {
            throw new PortfolioValidationException(fieldLabel + " is too short to be a valid HTTP(S) URL.");
        }

        String schemePrefix;
        int schemeLength;
        String candidatePrefix8 = trimmed.substring(0, Math.min(8, trimmed.length()));
        String candidatePrefix7 = trimmed.substring(0, Math.min(7, trimmed.length()));
        if (candidatePrefix8.equalsIgnoreCase(HTTPS_PREFIX)) {
            schemePrefix = HTTPS_PREFIX;
            schemeLength = 8;
        } else if (candidatePrefix7.equalsIgnoreCase(HTTP_PREFIX)) {
            schemePrefix = HTTP_PREFIX;
            schemeLength = 7;
        } else {
            throw new PortfolioValidationException(fieldLabel + " must start with https:// or http://.");
        }

        String remainder = trimmed.substring(schemeLength);
        char[] chars = StringNormalizer.extractChars(remainder);
        for (char ch : chars) {
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new PortfolioValidationException(fieldLabel + " must not contain whitespace or control characters.");
            }
        }

        String host = extractHostFromRemainder(remainder);
        if (host.isEmpty() || host.indexOf('.') <= 0 || host.charAt(0) == '.' || host.charAt(host.length() - 1) == '.') {
            throw new PortfolioValidationException(fieldLabel + " must contain a valid domain host.");
        }
        if ("localhost".compareToIgnoreCase(host) == 0) {
            throw new PortfolioValidationException(fieldLabel + " cannot reference localhost.");
        }

        StringBuilder normalized = new StringBuilder(trimmed.length());
        normalized.append(schemePrefix).append(remainder);
        return normalized.toString();
    }

    private static String extractHost(String trimmedUrl) {
        int schemeEnd = trimmedUrl.indexOf("://");
        if (schemeEnd < 0) {
            return "";
        }
        return extractHostFromRemainder(trimmedUrl.substring(schemeEnd + 3));
    }

    private static String extractHostFromRemainder(String remainder) {
        int slashIdx = remainder.indexOf('/');
        int queryIdx = remainder.indexOf('?');
        int end = remainder.length();
        if (slashIdx >= 0) {
            end = Math.min(end, slashIdx);
        }
        if (queryIdx >= 0) {
            end = Math.min(end, queryIdx);
        }
        String authority = remainder.substring(0, end);
        int portIdx = authority.indexOf(':');
        return portIdx >= 0 ? authority.substring(0, portIdx) : authority;
    }
}
