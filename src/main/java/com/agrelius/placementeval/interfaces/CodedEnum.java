package com.agrelius.placementeval.interfaces;

import java.util.Locale;
import java.util.Objects;

/**
 * Shared contract for domain enums persisted via canonical SQL string codes.
 */
public interface CodedEnum {

    /**
     * Canonical database and serialization code for this enum constant.
     */
    String code();

    /**
     * Resolves an enum constant from an explicit array of constants by canonical code.
     */
    static CodedEnum lookup(String typeName, CodedEnum[] constants, String rawCode) {
        Objects.requireNonNull(constants, "constants must not be null");
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException(typeName + " code must not be blank");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        for (CodedEnum constant : constants) {
            if (constant.code().equals(normalized)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("Unknown " + typeName + " code: " + rawCode);
    }
}
