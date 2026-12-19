package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Five behavioral and architectural trait axes scored across rubric questions.
 */
public enum TraitAxis implements CodedEnum {
    ANALYTICAL_RIGOR("ANALYTICAL_RIGOR", "Analytical Rigor"),
    COLLABORATION("COLLABORATION", "Collaboration"),
    SYSTEMS_THINKING("SYSTEMS_THINKING", "Systems Thinking"),
    OWNERSHIP("OWNERSHIP", "Ownership"),
    ADAPTABILITY("ADAPTABILITY", "Adaptability");

    private final String code;
    private final String displayName;

    TraitAxis(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public static TraitAxis fromCode(String rawCode) {
        return (TraitAxis) CodedEnum.lookup("TraitAxis", values(), rawCode);
    }
}
