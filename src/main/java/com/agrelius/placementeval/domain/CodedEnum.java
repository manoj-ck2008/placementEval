package com.agrelius.placementeval.domain;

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
     * Resolves an enum constant by its canonical code (case-insensitive, trimmed).
     */
    static <E extends Enum<E> & CodedEnum> E fromCode(Class<E> enumType, String rawCode) {
        Objects.requireNonNull(enumType, "enumType must not be null");
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException(enumType.getSimpleName() + " code must not be blank");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        for (E constant : enumType.getEnumConstants()) {
            if (constant.code().equals(normalized)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("Unknown " + enumType.getSimpleName() + " code: " + rawCode);
    }
}
