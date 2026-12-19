package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Per-topic mastery classification used in diagnostic scorecards and SQL views.
 */
public enum MasteryStatus implements CodedEnum {
    STRENGTH("STRENGTH", "Strength", 75.0),
    DEVELOPING("DEVELOPING", "Developing", 50.0),
    WEAKNESS("WEAKNESS", "Weakness", 0.0);

    private final String code;
    private final String displayName;
    private final double minAccuracyPct;

    MasteryStatus(String code, String displayName, double minAccuracyPct) {
        this.code = code;
        this.displayName = displayName;
        this.minAccuracyPct = minAccuracyPct;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public double minAccuracyPct() {
        return minAccuracyPct;
    }

    /**
     * Maps topic accuracy percentage to Strength (>= 75), Developing (50..74.99), or Weakness (< 50).
     */
    public static MasteryStatus fromAccuracy(double accuracyPct) {
        if (accuracyPct >= STRENGTH.minAccuracyPct) {
            return STRENGTH;
        }
        if (accuracyPct >= DEVELOPING.minAccuracyPct) {
            return DEVELOPING;
        }
        return WEAKNESS;
    }

    public static MasteryStatus fromCode(String rawCode) {
        return (MasteryStatus) CodedEnum.lookup("MasteryStatus", values(), rawCode);
    }
}
