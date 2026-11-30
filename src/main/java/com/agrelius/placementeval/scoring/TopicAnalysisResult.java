package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Aggregated per-topic diagnostic result separating topics into Strengths, Developing, Weaknesses,
 * and a PriorityQueue-ordered remediation roadmap.
 */
public record TopicAnalysisResult(
        Map<TopicDomain, TopicMetric> metricsByTopic,
        List<TopicMetric> strengths,
        List<TopicMetric> developing,
        List<TopicMetric> weaknesses,
        List<RemediationAction> orderedRemediation
) {
    public TopicAnalysisResult {
        metricsByTopic = metricsByTopic != null
                ? Collections.unmodifiableMap(new HashMap<>(metricsByTopic))
                : Map.of();
        strengths = strengths != null ? List.copyOf(strengths) : List.of();
        developing = developing != null ? List.copyOf(developing) : List.of();
        weaknesses = weaknesses != null ? List.copyOf(weaknesses) : List.of();
        orderedRemediation = orderedRemediation != null ? List.copyOf(orderedRemediation) : List.of();
    }

    /**
     * Returns a fresh PriorityQueue ordered by largest accuracy deficit first.
     */
    public PriorityQueue<RemediationAction> remediationQueue() {
        return new PriorityQueue<>(orderedRemediation);
    }
}
