package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Timed assessment session taken by a candidate against an AssessmentBlueprint.
 */
public record Attempt(
        UUID id,
        UUID userId,
        UUID blueprintId,
        Instant startedAt,
        Instant submittedAt,
        int elapsedSeconds,
        boolean autoSubmitted,
        double testScorePct,
        double portfolioScorePct,
        double compositePri,
        ReadinessBand readinessBand
) {
    public Attempt {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        Objects.requireNonNull(startedAt, "startedAt must not be null");
        if (elapsedSeconds < 0) {
            throw new IllegalArgumentException("elapsedSeconds must be non-negative: " + elapsedSeconds);
        }
        Objects.requireNonNull(readinessBand, "readinessBand must not be null");
    }

    public boolean isSubmitted() {
        return submittedAt != null;
    }
}
