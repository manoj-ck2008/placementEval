package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.TraitAxis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Output of WeightedScoringEngine containing clamped test percentage, evaluated responses,
 * review entries, and 5-axis trait profile.
 */
public final class WeightedScoringResult {

    private final double totalEarnedWeight;
    private final double totalMaxWeight;
    private final double testScorePct;
    private final List<AttemptResponse> evaluatedResponses;
    private final List<ReviewEntry> reviewEntries;
    private final Map<TraitAxis, Double> traitProfile;

    public WeightedScoringResult(
            double totalEarnedWeight,
            double totalMaxWeight,
            double testScorePct,
            List<AttemptResponse> evaluatedResponses,
            List<ReviewEntry> reviewEntries,
            Map<TraitAxis, Double> traitProfile
    ) {
        this.totalEarnedWeight = totalEarnedWeight;
        this.totalMaxWeight = totalMaxWeight;
        this.testScorePct = testScorePct;
        this.evaluatedResponses = evaluatedResponses != null
                ? Collections.unmodifiableList(new ArrayList<>(evaluatedResponses))
                : Collections.emptyList();
        this.reviewEntries = reviewEntries != null
                ? Collections.unmodifiableList(new ArrayList<>(reviewEntries))
                : Collections.emptyList();
        if (traitProfile != null && !traitProfile.isEmpty()) {
            this.traitProfile = Collections.unmodifiableMap(new HashMap<>(traitProfile));
        } else {
            this.traitProfile = Collections.emptyMap();
        }
    }

    public double totalEarnedWeight() {
        return totalEarnedWeight;
    }

    public double totalMaxWeight() {
        return totalMaxWeight;
    }

    public double testScorePct() {
        return testScorePct;
    }

    public List<AttemptResponse> evaluatedResponses() {
        return evaluatedResponses;
    }

    public List<ReviewEntry> reviewEntries() {
        return reviewEntries;
    }

    public Map<TraitAxis, Double> traitProfile() {
        return traitProfile;
    }

    public LinkedList<ReviewEntry> reviewEntriesAsLinkedList() {
        return new LinkedList<>(reviewEntries);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof WeightedScoringResult)) {
            return false;
        }
        WeightedScoringResult that = (WeightedScoringResult) other;
        return Double.compare(totalEarnedWeight, that.totalEarnedWeight) == 0
                && Double.compare(totalMaxWeight, that.totalMaxWeight) == 0
                && Double.compare(testScorePct, that.testScorePct) == 0
                && Objects.equals(evaluatedResponses, that.evaluatedResponses)
                && Objects.equals(reviewEntries, that.reviewEntries)
                && Objects.equals(traitProfile, that.traitProfile);
    }

    @Override
    public int hashCode() {
        return Objects.hash(totalEarnedWeight, totalMaxWeight, testScorePct,
                evaluatedResponses, reviewEntries, traitProfile);
    }

    @Override
    public String toString() {
        return "WeightedScoringResult[testScorePct=" + testScorePct + "]";
    }
}
