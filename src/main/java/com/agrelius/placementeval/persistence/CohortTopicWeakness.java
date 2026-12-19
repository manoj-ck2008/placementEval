package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;

/**
 * Aggregated batch-level topic performance row for the Evaluator cohort weakness heatmap.
 */
public final class CohortTopicWeakness {

    private final String batchCode;
    private final TopicDomain topicDomain;
    private final int sampleCount;
    private final double avgAccuracyPct;
    private final double minAccuracyPct;
    private final double maxAccuracyPct;
    private final int weaknessCount;

    public CohortTopicWeakness(
            String batchCode,
            TopicDomain topicDomain,
            int sampleCount,
            double avgAccuracyPct,
            double minAccuracyPct,
            double maxAccuracyPct,
            int weaknessCount
    ) {
        this.batchCode = Objects.requireNonNull(batchCode, "batchCode must not be null");
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        if (sampleCount < 0 || weaknessCount < 0) {
            throw new IllegalArgumentException("sampleCount and weaknessCount must be non-negative");
        }
        this.sampleCount = sampleCount;
        this.avgAccuracyPct = avgAccuracyPct;
        this.minAccuracyPct = minAccuracyPct;
        this.maxAccuracyPct = maxAccuracyPct;
        this.weaknessCount = weaknessCount;
    }

    public String batchCode() {
        return batchCode;
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public int sampleCount() {
        return sampleCount;
    }

    public double avgAccuracyPct() {
        return avgAccuracyPct;
    }

    public double minAccuracyPct() {
        return minAccuracyPct;
    }

    public double maxAccuracyPct() {
        return maxAccuracyPct;
    }

    public int weaknessCount() {
        return weaknessCount;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CohortTopicWeakness)) {
            return false;
        }
        CohortTopicWeakness that = (CohortTopicWeakness) other;
        return sampleCount == that.sampleCount
                && Double.compare(avgAccuracyPct, that.avgAccuracyPct) == 0
                && Double.compare(minAccuracyPct, that.minAccuracyPct) == 0
                && Double.compare(maxAccuracyPct, that.maxAccuracyPct) == 0
                && weaknessCount == that.weaknessCount
                && Objects.equals(batchCode, that.batchCode)
                && topicDomain == that.topicDomain;
    }

    @Override
    public int hashCode() {
        return Objects.hash(batchCode, topicDomain, sampleCount, avgAccuracyPct,
                minAccuracyPct, maxAccuracyPct, weaknessCount);
    }

    @Override
    public String toString() {
        return "CohortTopicWeakness[batchCode=" + batchCode + ", topicDomain=" + topicDomain + "]";
    }
}
