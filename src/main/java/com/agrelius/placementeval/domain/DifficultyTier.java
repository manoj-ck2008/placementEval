package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Question difficulty tier with calibrated weight multipliers.
 */
public enum DifficultyTier implements CodedEnum {
    EASY("EASY", "Easy", 1.00),
    MEDIUM("MEDIUM", "Medium", 1.25),
    HARD("HARD", "Hard", 1.50);

    private final String code;
    private final String displayName;
    private final double multiplier;

    DifficultyTier(String code, String displayName, double multiplier) {
        this.code = code;
        this.displayName = displayName;
        this.multiplier = multiplier;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public double multiplier() {
        return multiplier;
    }

    public static DifficultyTier fromCode(String rawCode) {
        return (DifficultyTier) CodedEnum.lookup("DifficultyTier", values(), rawCode);
    }
}
