package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;

/**
 * Aggregated batch-level topic performance row for the Evaluator cohort weakness heatmap.
 */
public record CohortTopicWeakness(
        String batchCode,
        TopicDomain topicDomain,
        int sampleCount,
        double avgAccuracyPct,
        double minAccuracyPct,
        double maxAccuracyPct,
        int weaknessCount
) {
    public CohortTopicWeakness {
        Objects.requireNonNull(batchCode, "batchCode must not be null");
        Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        if (sampleCount < 0 || weaknessCount < 0) {
            throw new IllegalArgumentException("sampleCount and weaknessCount must be non-negative");
        }
    }
}
