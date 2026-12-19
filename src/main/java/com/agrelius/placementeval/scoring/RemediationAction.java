package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;

/**
 * Prioritized study remediation recommendation ordered by largest accuracy deficit first.
 */
public final class RemediationAction implements Comparable<RemediationAction> {

    private final TopicDomain topicDomain;
    private final double currentAccuracyPct;
    private final double targetAccuracyPct;
    private final double deficitPct;
    private final MasteryStatus masteryStatus;
    private final String recommendedFocus;

    public RemediationAction(
            TopicDomain topicDomain,
            double currentAccuracyPct,
            double targetAccuracyPct,
            double deficitPct,
            MasteryStatus masteryStatus,
            String recommendedFocus
    ) {
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        this.currentAccuracyPct = currentAccuracyPct;
        this.targetAccuracyPct = targetAccuracyPct;
        this.deficitPct = Math.max(0.0, deficitPct);
        this.masteryStatus = Objects.requireNonNull(masteryStatus, "masteryStatus must not be null");
        this.recommendedFocus = Objects.requireNonNull(recommendedFocus, "recommendedFocus must not be null");
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public double currentAccuracyPct() {
        return currentAccuracyPct;
    }

    public double targetAccuracyPct() {
        return targetAccuracyPct;
    }

    public double deficitPct() {
        return deficitPct;
    }

    public MasteryStatus masteryStatus() {
        return masteryStatus;
    }

    public String recommendedFocus() {
        return recommendedFocus;
    }

    @Override
    public int compareTo(RemediationAction other) {
        int byDeficitDesc = Double.compare(other.deficitPct, this.deficitPct);
        if (byDeficitDesc != 0) {
            return byDeficitDesc;
        }
        int byAccuracyAsc = Double.compare(this.currentAccuracyPct, other.currentAccuracyPct);
        if (byAccuracyAsc != 0) {
            return byAccuracyAsc;
        }
        return Integer.compare(this.topicDomain.ordinal(), other.topicDomain.ordinal());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RemediationAction)) {
            return false;
        }
        RemediationAction that = (RemediationAction) other;
        return Double.compare(currentAccuracyPct, that.currentAccuracyPct) == 0
                && Double.compare(targetAccuracyPct, that.targetAccuracyPct) == 0
                && Double.compare(deficitPct, that.deficitPct) == 0
                && topicDomain == that.topicDomain
                && masteryStatus == that.masteryStatus
                && Objects.equals(recommendedFocus, that.recommendedFocus);
    }

    @Override
    public int hashCode() {
        return Objects.hash(topicDomain, currentAccuracyPct, targetAccuracyPct,
                deficitPct, masteryStatus, recommendedFocus);
    }

    @Override
    public String toString() {
        return "RemediationAction[topicDomain=" + topicDomain + ", deficitPct=" + deficitPct + "]";
    }
}
