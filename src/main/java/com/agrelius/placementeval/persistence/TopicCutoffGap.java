package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;

/**
 * SQL-computed topic gap between a company role cutoff and a candidate's achieved topic accuracy.
 */
public final class TopicCutoffGap {

    private final TopicDomain topicDomain;
    private final double minTopicPct;
    private final double candidateAccuracyPct;
    private final double deficitPct;

    public TopicCutoffGap(
            TopicDomain topicDomain,
            double minTopicPct,
            double candidateAccuracyPct,
            double deficitPct
    ) {
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        this.minTopicPct = minTopicPct;
        this.candidateAccuracyPct = candidateAccuracyPct;
        this.deficitPct = deficitPct;
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public double minTopicPct() {
        return minTopicPct;
    }

    public double candidateAccuracyPct() {
        return candidateAccuracyPct;
    }

    public double deficitPct() {
        return deficitPct;
    }

    public boolean met() {
        return deficitPct <= 0.0001;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TopicCutoffGap)) {
            return false;
        }
        TopicCutoffGap that = (TopicCutoffGap) other;
        return Double.compare(minTopicPct, that.minTopicPct) == 0
                && Double.compare(candidateAccuracyPct, that.candidateAccuracyPct) == 0
                && Double.compare(deficitPct, that.deficitPct) == 0
                && topicDomain == that.topicDomain;
    }

    @Override
    public int hashCode() {
        return Objects.hash(topicDomain, minTopicPct, candidateAccuracyPct, deficitPct);
    }

    @Override
    public String toString() {
        return "TopicCutoffGap[topicDomain=" + topicDomain + ", deficitPct=" + deficitPct + "]";
    }
}
