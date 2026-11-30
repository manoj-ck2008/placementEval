package com.agrelius.placementeval.scoring;

/**
 * Interactive Solution Review filter modes.
 */
public enum ReviewFilterMode {
    ALL("All Questions"),
    INCORRECT("Incorrect / Sub-Optimal"),
    FLAGGED("Flagged for Review"),
    WEAK_TOPICS("Weak Topics");

    private final String label;

    ReviewFilterMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
