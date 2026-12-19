package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable per-attempt topic performance summary reporting earned/max points, accuracy, and mastery status.
 */
public final class TopicMetric {

    private final UUID id;
    private final UUID attemptId;
    private final TopicDomain topicDomain;
    private final double earnedPoints;
    private final double maxPoints;
    private final double accuracyPct;
    private final MasteryStatus masteryStatus;

    public TopicMetric(
            UUID id,
            UUID attemptId,
            TopicDomain topicDomain,
            double earnedPoints,
            double maxPoints,
            double accuracyPct,
            MasteryStatus masteryStatus
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.attemptId = Objects.requireNonNull(attemptId, "attemptId must not be null");
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        this.earnedPoints = earnedPoints;
        this.maxPoints = maxPoints;
        this.accuracyPct = accuracyPct;
        this.masteryStatus = Objects.requireNonNull(masteryStatus, "masteryStatus must not be null");
    }

    public UUID id() {
        return id;
    }

    public UUID attemptId() {
        return attemptId;
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public double earnedPoints() {
        return earnedPoints;
    }

    public double maxPoints() {
        return maxPoints;
    }

    public double accuracyPct() {
        return accuracyPct;
    }

    public MasteryStatus masteryStatus() {
        return masteryStatus;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TopicMetric)) {
            return false;
        }
        TopicMetric that = (TopicMetric) other;
        return Double.compare(earnedPoints, that.earnedPoints) == 0
                && Double.compare(maxPoints, that.maxPoints) == 0
                && Double.compare(accuracyPct, that.accuracyPct) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(attemptId, that.attemptId)
                && topicDomain == that.topicDomain
                && masteryStatus == that.masteryStatus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, attemptId, topicDomain, earnedPoints, maxPoints, accuracyPct, masteryStatus);
    }

    @Override
    public String toString() {
        return "TopicMetric[topicDomain=" + topicDomain + ", accuracyPct=" + accuracyPct + "]";
    }
}
