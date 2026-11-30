package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable per-attempt topic performance summary reporting earned/max points, accuracy, and mastery status.
 */
public record TopicMetric(
        UUID id,
        UUID attemptId,
        TopicDomain topicDomain,
        double earnedPoints,
        double maxPoints,
        double accuracyPct,
        MasteryStatus masteryStatus
) {
    public TopicMetric {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        Objects.requireNonNull(masteryStatus, "masteryStatus must not be null");
    }
}
