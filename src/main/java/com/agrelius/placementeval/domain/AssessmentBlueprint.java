package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Published evaluation configuration defining duration, ordered questions, and PRI pillar weights.
 */
public record AssessmentBlueprint(
        UUID id,
        String title,
        String description,
        int durationSeconds,
        double testWeightPct,
        double portfolioWeightPct,
        double passingPri,
        boolean published,
        Instant createdAt,
        List<UUID> questionIds
) {
    public AssessmentBlueprint {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(description, "description must not be null");
        if (durationSeconds < 60) {
            throw new IllegalArgumentException("durationSeconds must be at least 60: " + durationSeconds);
        }
        validatePercentage(testWeightPct, "testWeightPct");
        validatePercentage(portfolioWeightPct, "portfolioWeightPct");
        validatePercentage(passingPri, "passingPri");
        if (Math.abs((testWeightPct + portfolioWeightPct) - 100.0) > 0.01) {
            throw new IllegalArgumentException("testWeightPct + portfolioWeightPct must sum to 100.0");
        }
        createdAt = createdAt != null ? createdAt : Instant.now();
        questionIds = questionIds != null ? List.copyOf(questionIds) : List.of();
    }

    private static void validatePercentage(double value, String fieldName) {
        if (!Double.isFinite(value) || value < 0.0 || value > 100.0) {
            throw new IllegalArgumentException(fieldName + " must be in [0, 100]: " + value);
        }
    }
}
