package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Published evaluation configuration defining duration, ordered questions, and PRI pillar weights.
 */
public final class AssessmentBlueprint {

    private final UUID id;
    private final String title;
    private final String description;
    private final int durationSeconds;
    private final double testWeightPct;
    private final double portfolioWeightPct;
    private final double passingPri;
    private final boolean published;
    private final Instant createdAt;
    private final List<UUID> questionIds;

    public AssessmentBlueprint(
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
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
        if (durationSeconds < 60) {
            throw new IllegalArgumentException("durationSeconds must be at least 60: " + durationSeconds);
        }
        validatePercentage(testWeightPct, "testWeightPct");
        validatePercentage(portfolioWeightPct, "portfolioWeightPct");
        validatePercentage(passingPri, "passingPri");
        if (Math.abs((testWeightPct + portfolioWeightPct) - 100.0) > 0.01) {
            throw new IllegalArgumentException("testWeightPct + portfolioWeightPct must sum to 100.0");
        }
        this.durationSeconds = durationSeconds;
        this.testWeightPct = testWeightPct;
        this.portfolioWeightPct = portfolioWeightPct;
        this.passingPri = passingPri;
        this.published = published;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.questionIds = questionIds != null
                ? Collections.unmodifiableList(new ArrayList<>(questionIds))
                : Collections.emptyList();
    }

    public UUID id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public int durationSeconds() {
        return durationSeconds;
    }

    public double testWeightPct() {
        return testWeightPct;
    }

    public double portfolioWeightPct() {
        return portfolioWeightPct;
    }

    public double passingPri() {
        return passingPri;
    }

    public boolean published() {
        return published;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public List<UUID> questionIds() {
        return questionIds;
    }

    private static void validatePercentage(double value, String fieldName) {
        if (!Double.isFinite(value) || value < 0.0 || value > 100.0) {
            throw new IllegalArgumentException(fieldName + " must be in [0, 100]: " + value);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AssessmentBlueprint)) {
            return false;
        }
        AssessmentBlueprint that = (AssessmentBlueprint) other;
        return durationSeconds == that.durationSeconds
                && Double.compare(testWeightPct, that.testWeightPct) == 0
                && Double.compare(portfolioWeightPct, that.portfolioWeightPct) == 0
                && Double.compare(passingPri, that.passingPri) == 0
                && published == that.published
                && Objects.equals(id, that.id)
                && Objects.equals(title, that.title)
                && Objects.equals(description, that.description)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(questionIds, that.questionIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, durationSeconds, testWeightPct,
                portfolioWeightPct, passingPri, published, createdAt, questionIds);
    }

    @Override
    public String toString() {
        return "AssessmentBlueprint[id=" + id + ", title=" + title + ", durationSeconds=" + durationSeconds + "]";
    }
}
