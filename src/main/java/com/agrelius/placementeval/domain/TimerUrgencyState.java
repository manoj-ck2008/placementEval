package com.agrelius.placementeval.domain;

import com.agrelius.placementeval.interfaces.CodedEnum;

/**
 * Countdown urgency states driving the dynamic assessment timer header.
 */
public enum TimerUrgencyState implements CodedEnum {
    EMERALD("EMERALD", "On Track", 301, "#3DD68C"),
    AMBER("AMBER", "Warning", 61, "#F2B84B"),
    CRIMSON("CRIMSON", "Critical", 0, "#FF5D73");

    private final String code;
    private final String displayName;
    private final int minSecondsInclusive;
    private final String hexColor;

    TimerUrgencyState(String code, String displayName, int minSecondsInclusive, String hexColor) {
        this.code = code;
        this.displayName = displayName;
        this.minSecondsInclusive = minSecondsInclusive;
        this.hexColor = hexColor;
    }

    @Override
    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public int minSecondsInclusive() {
        return minSecondsInclusive;
    }

    public String hexColor() {
        return hexColor;
    }

    /**
     * Resolves urgency state: Emerald (> 5:00), Amber (<= 5:00 and > 1:00), Crimson (<= 1:00).
     */
    public static TimerUrgencyState fromRemainingSeconds(int remainingSeconds) {
        if (remainingSeconds > 300) {
            return EMERALD;
        }
        if (remainingSeconds > 60) {
            return AMBER;
        }
        return CRIMSON;
    }

    public static TimerUrgencyState fromCode(String rawCode) {
        return (TimerUrgencyState) CodedEnum.lookup("TimerUrgencyState", values(), rawCode);
    }
}
