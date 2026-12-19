package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Aggregated per-topic diagnostic result separating topics into Strengths, Developing, Weaknesses,
 * and a PriorityQueue-ordered remediation roadmap.
 */
public final class TopicAnalysisResult {

    private final Map<TopicDomain, TopicMetric> metricsByTopic;
    private final List<TopicMetric> strengths;
    private final List<TopicMetric> developing;
    private final List<TopicMetric> weaknesses;
    private final List<RemediationAction> orderedRemediation;

    public TopicAnalysisResult(
            Map<TopicDomain, TopicMetric> metricsByTopic,
            List<TopicMetric> strengths,
            List<TopicMetric> developing,
            List<TopicMetric> weaknesses,
            List<RemediationAction> orderedRemediation
    ) {
        this.metricsByTopic = metricsByTopic != null
                ? Collections.unmodifiableMap(new HashMap<>(metricsByTopic))
                : Collections.emptyMap();
        this.strengths = strengths != null
                ? Collections.unmodifiableList(new ArrayList<>(strengths))
                : Collections.emptyList();
        this.developing = developing != null
                ? Collections.unmodifiableList(new ArrayList<>(developing))
                : Collections.emptyList();
        this.weaknesses = weaknesses != null
                ? Collections.unmodifiableList(new ArrayList<>(weaknesses))
                : Collections.emptyList();
        this.orderedRemediation = orderedRemediation != null
                ? Collections.unmodifiableList(new ArrayList<>(orderedRemediation))
                : Collections.emptyList();
    }

    public Map<TopicDomain, TopicMetric> metricsByTopic() {
        return metricsByTopic;
    }

    public List<TopicMetric> strengths() {
        return strengths;
    }

    public List<TopicMetric> developing() {
        return developing;
    }

    public List<TopicMetric> weaknesses() {
        return weaknesses;
    }

    public List<RemediationAction> orderedRemediation() {
        return orderedRemediation;
    }

    /**
     * Returns a fresh PriorityQueue ordered by largest accuracy deficit first.
     */
    public PriorityQueue<RemediationAction> remediationQueue() {
        return new PriorityQueue<>(orderedRemediation);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TopicAnalysisResult)) {
            return false;
        }
        TopicAnalysisResult that = (TopicAnalysisResult) other;
        return Objects.equals(metricsByTopic, that.metricsByTopic)
                && Objects.equals(strengths, that.strengths)
                && Objects.equals(developing, that.developing)
                && Objects.equals(weaknesses, that.weaknesses)
                && Objects.equals(orderedRemediation, that.orderedRemediation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(metricsByTopic, strengths, developing, weaknesses, orderedRemediation);
    }

    @Override
    public String toString() {
        return "TopicAnalysisResult[topics=" + metricsByTopic.size() + ", weaknesses=" + weaknesses.size() + "]";
    }
}
