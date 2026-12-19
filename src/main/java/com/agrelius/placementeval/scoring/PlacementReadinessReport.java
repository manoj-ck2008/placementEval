package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable final composite evaluation report combining weighted assessment results,
 * topic mastery buckets, 5-axis trait profile, portfolio summary, and Solution Review entries.
 */
public final class PlacementReadinessReport {

    private final UUID attemptId;
    private final UUID userId;
    private final UUID blueprintId;
    private final double testScorePct;
    private final double portfolioScorePct;
    private final double compositePri;
    private final ReadinessBand readinessBand;
    private final boolean passedBlueprintThreshold;
    private final Map<TopicDomain, TopicMetric> topicMetrics;
    private final List<TopicMetric> strengths;
    private final List<TopicMetric> developing;
    private final List<TopicMetric> weaknesses;
    private final List<RemediationAction> remediationRoadmap;
    private final Map<TraitAxis, Double> traitProfile;
    private final Set<String> masteredTechStacks;
    private final LinkedList<ReviewEntry> reviewEntries;

    public PlacementReadinessReport(
            UUID attemptId,
            UUID userId,
            UUID blueprintId,
            double testScorePct,
            double portfolioScorePct,
            double compositePri,
            ReadinessBand readinessBand,
            boolean passedBlueprintThreshold,
            Map<TopicDomain, TopicMetric> topicMetrics,
            List<TopicMetric> strengths,
            List<TopicMetric> developing,
            List<TopicMetric> weaknesses,
            List<RemediationAction> remediationRoadmap,
            Map<TraitAxis, Double> traitProfile,
            Set<String> masteredTechStacks,
            List<ReviewEntry> reviewEntries
    ) {
        this.attemptId = Objects.requireNonNull(attemptId, "attemptId must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.blueprintId = Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        this.testScorePct = testScorePct;
        this.portfolioScorePct = portfolioScorePct;
        this.compositePri = compositePri;
        this.readinessBand = Objects.requireNonNull(readinessBand, "readinessBand must not be null");
        this.passedBlueprintThreshold = passedBlueprintThreshold;
        this.topicMetrics = topicMetrics != null
                ? Collections.unmodifiableMap(new HashMap<>(topicMetrics))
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
        this.remediationRoadmap = remediationRoadmap != null
                ? Collections.unmodifiableList(new ArrayList<>(remediationRoadmap))
                : Collections.emptyList();
        this.traitProfile = (traitProfile != null && !traitProfile.isEmpty())
                ? Collections.unmodifiableMap(new HashMap<>(traitProfile))
                : Collections.emptyMap();
        this.masteredTechStacks = masteredTechStacks != null
                ? Collections.unmodifiableSet(new HashSet<>(masteredTechStacks))
                : Collections.emptySet();
        this.reviewEntries = reviewEntries != null ? new LinkedList<>(reviewEntries) : new LinkedList<>();
    }

    public UUID attemptId() {
        return attemptId;
    }

    public UUID userId() {
        return userId;
    }

    public UUID blueprintId() {
        return blueprintId;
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

    public boolean passedBlueprintThreshold() {
        return passedBlueprintThreshold;
    }

    public Map<TopicDomain, TopicMetric> topicMetrics() {
        return topicMetrics;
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

    public List<RemediationAction> remediationRoadmap() {
        return remediationRoadmap;
    }

    public PriorityQueue<RemediationAction> remediationQueue() {
        return new PriorityQueue<>(remediationRoadmap);
    }

    public Map<TraitAxis, Double> traitProfile() {
        return traitProfile;
    }

    public Set<String> masteredTechStacks() {
        return masteredTechStacks;
    }

    public LinkedList<ReviewEntry> reviewEntries() {
        return new LinkedList<>(reviewEntries);
    }

    public Set<TopicDomain> weakTopics() {
        Set<TopicDomain> weak = new HashSet<>();
        for (TopicMetric metric : weaknesses) {
            if (metric.masteryStatus() == MasteryStatus.WEAKNESS) {
                weak.add(metric.topicDomain());
            }
        }
        return Collections.unmodifiableSet(weak);
    }
}
