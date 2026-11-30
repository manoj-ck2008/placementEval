package com.agrelius.placementeval.scoring;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Result of evaluating a candidate's proof-of-work PortfolioArtifact collection.
 */
public record PortfolioEvaluationSummary(
        double portfolioScorePct,
        int totalProjects,
        int verifiedProjects,
        Set<String> uniqueTechStacks,
        List<Double> perArtifactScores
) {
    public PortfolioEvaluationSummary {
        uniqueTechStacks = uniqueTechStacks != null
                ? Collections.unmodifiableSet(new HashSet<>(uniqueTechStacks))
                : Set.of();
        perArtifactScores = perArtifactScores != null ? List.copyOf(perArtifactScores) : List.of();
    }
}
