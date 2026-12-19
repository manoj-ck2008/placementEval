package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Readiness band derived from a candidate's composite Placement Readiness Index (PRI).
 */
public enum ReadinessBand implements CodedEnum {
    ELITE_READY("ELITE_READY", "Elite Ready", 85.0),
    PLACEMENT_READY("PLACEMENT_READY", "Placement Ready", 70.0),
    DEVELOPING("DEVELOPING", "Developing", 50.0),
    NEEDS_INTERVENTION("NEEDS_INTERVENTION", "Needs Intervention", 0.0);

    private final String code;
    private final String displayName;
    private final double minPri;

    ReadinessBand(String code, String displayName, double minPri) {
        this.code = code;
        this.displayName = displayName;
        this.minPri = minPri;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public double minPri() {
        return minPri;
    }

    /**
     * Classifies a 0-to-100 Placement Readiness Index into its canonical band.
     */
    public static ReadinessBand fromPri(double pri) {
        if (pri >= ELITE_READY.minPri) {
            return ELITE_READY;
        }
        if (pri >= PLACEMENT_READY.minPri) {
            return PLACEMENT_READY;
        }
        if (pri >= DEVELOPING.minPri) {
            return DEVELOPING;
        }
        return NEEDS_INTERVENTION;
    }

    public static ReadinessBand fromCode(String rawCode) {
        return (ReadinessBand) CodedEnum.lookup("ReadinessBand", values(), rawCode);
    }
}
