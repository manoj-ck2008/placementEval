package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;

/**
 * Prioritized study remediation recommendation ordered by largest accuracy deficit first.
 */
public record RemediationAction(
        TopicDomain topicDomain,
        double currentAccuracyPct,
        double targetAccuracyPct,
        double deficitPct,
        MasteryStatus masteryStatus,
        String recommendedFocus
) implements Comparable<RemediationAction> {

    public RemediationAction {
        Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        Objects.requireNonNull(masteryStatus, "masteryStatus must not be null");
        Objects.requireNonNull(recommendedFocus, "recommendedFocus must not be null");
        deficitPct = Math.max(0.0, deficitPct);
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
}
