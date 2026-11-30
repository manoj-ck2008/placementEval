package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.TraitAxis;
import java.util.EnumMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * Output of WeightedScoringEngine containing clamped test percentage, evaluated responses,
 * review entries, and 5-axis trait profile.
 */
public record WeightedScoringResult(
        double totalEarnedWeight,
        double totalMaxWeight,
        double testScorePct,
        List<AttemptResponse> evaluatedResponses,
        List<ReviewEntry> reviewEntries,
        Map<TraitAxis, Double> traitProfile
) {
    public WeightedScoringResult {
        evaluatedResponses = evaluatedResponses != null ? List.copyOf(evaluatedResponses) : List.of();
        reviewEntries = reviewEntries != null ? List.copyOf(reviewEntries) : List.of();
        if (traitProfile != null && !traitProfile.isEmpty()) {
            traitProfile = Map.copyOf(new EnumMap<>(traitProfile));
        } else {
            traitProfile = Map.of();
        }
    }

    public LinkedList<ReviewEntry> reviewEntriesAsLinkedList() {
        return new LinkedList<>(reviewEntries);
    }
}
