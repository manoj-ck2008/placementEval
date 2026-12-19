package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Timed assessment session taken by a candidate against an AssessmentBlueprint.
 */
public final class Attempt {

    private final UUID id;
    private final UUID userId;
    private final UUID blueprintId;
    private final Instant startedAt;
    private final Instant submittedAt;
    private final int elapsedSeconds;
    private final boolean autoSubmitted;
    private final double testScorePct;
    private final double portfolioScorePct;
    private final double compositePri;
    private final ReadinessBand readinessBand;

    public Attempt(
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
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.blueprintId = Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt must not be null");
        this.submittedAt = submittedAt;
        if (elapsedSeconds < 0) {
            throw new IllegalArgumentException("elapsedSeconds must be non-negative: " + elapsedSeconds);
        }
        this.elapsedSeconds = elapsedSeconds;
        this.autoSubmitted = autoSubmitted;
        this.testScorePct = testScorePct;
        this.portfolioScorePct = portfolioScorePct;
        this.compositePri = compositePri;
        this.readinessBand = Objects.requireNonNull(readinessBand, "readinessBand must not be null");
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public UUID blueprintId() {
        return blueprintId;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Instant submittedAt() {
        return submittedAt;
    }

    public int elapsedSeconds() {
        return elapsedSeconds;
    }

    public boolean autoSubmitted() {
        return autoSubmitted;
    }

    public double testScorePct() {
        return testScorePct;
    }

    public double portfolioScorePct() {
        return portfolioScorePct;
    }

    public double compositePri() {
        return compositePri;
    }

    public ReadinessBand readinessBand() {
        return readinessBand;
    }

    public boolean isSubmitted() {
        return submittedAt != null;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Attempt)) {
            return false;
        }
        Attempt that = (Attempt) other;
        return elapsedSeconds == that.elapsedSeconds
                && autoSubmitted == that.autoSubmitted
                && Double.compare(testScorePct, that.testScorePct) == 0
                && Double.compare(portfolioScorePct, that.portfolioScorePct) == 0
                && Double.compare(compositePri, that.compositePri) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(userId, that.userId)
                && Objects.equals(blueprintId, that.blueprintId)
                && Objects.equals(startedAt, that.startedAt)
                && Objects.equals(submittedAt, that.submittedAt)
                && readinessBand == that.readinessBand;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, userId, blueprintId, startedAt, submittedAt, elapsedSeconds,
                autoSubmitted, testScorePct, portfolioScorePct, compositePri, readinessBand);
    }

    @Override
    public String toString() {
        return "Attempt[id=" + id + ", userId=" + userId + ", compositePri=" + compositePri + "]";
    }
}
