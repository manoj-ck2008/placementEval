package com.agrelius.placementeval.scoring;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Result of evaluating a candidate's proof-of-work PortfolioArtifact collection.
 */
public final class PortfolioEvaluationSummary {

    private final double portfolioScorePct;
    private final int totalProjects;
    private final int verifiedProjects;
    private final Set<String> uniqueTechStacks;
    private final List<Double> perArtifactScores;

    public PortfolioEvaluationSummary(
            double portfolioScorePct,
            int totalProjects,
            int verifiedProjects,
            Set<String> uniqueTechStacks,
            List<Double> perArtifactScores
    ) {
        this.portfolioScorePct = portfolioScorePct;
        this.totalProjects = totalProjects;
        this.verifiedProjects = verifiedProjects;
        this.uniqueTechStacks = uniqueTechStacks != null
                ? Collections.unmodifiableSet(new HashSet<>(uniqueTechStacks))
                : Collections.emptySet();
        this.perArtifactScores = perArtifactScores != null
                ? Collections.unmodifiableList(new ArrayList<>(perArtifactScores))
                : Collections.emptyList();
    }

    public double portfolioScorePct() {
        return portfolioScorePct;
    }

    public int totalProjects() {
        return totalProjects;
    }

    public int verifiedProjects() {
        return verifiedProjects;
    }

    public Set<String> uniqueTechStacks() {
        return uniqueTechStacks;
    }

    public List<Double> perArtifactScores() {
        return perArtifactScores;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PortfolioEvaluationSummary)) {
            return false;
        }
        PortfolioEvaluationSummary that = (PortfolioEvaluationSummary) other;
        return Double.compare(portfolioScorePct, that.portfolioScorePct) == 0
                && totalProjects == that.totalProjects
                && verifiedProjects == that.verifiedProjects
                && Objects.equals(uniqueTechStacks, that.uniqueTechStacks)
                && Objects.equals(perArtifactScores, that.perArtifactScores);
    }

    @Override
    public int hashCode() {
        return Objects.hash(portfolioScorePct, totalProjects, verifiedProjects, uniqueTechStacks, perArtifactScores);
    }

    @Override
    public String toString() {
        return "PortfolioEvaluationSummary[score=" + portfolioScorePct + ", total=" + totalProjects + "]";
    }
}
