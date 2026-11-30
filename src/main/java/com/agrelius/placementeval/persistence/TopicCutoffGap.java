package com.agrelius.placementeval.persistence;

import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;

/**
 * SQL-computed topic gap between a company role cutoff and a candidate's achieved topic accuracy.
 */
public record TopicCutoffGap(
        TopicDomain topicDomain,
        double minTopicPct,
        double candidateAccuracyPct,
        double deficitPct
) {
    public TopicCutoffGap {
        Objects.requireNonNull(topicDomain, "topicDomain must not be null");
    }

    public boolean met() {
        return deficitPct <= 0.0001;
    }
}
