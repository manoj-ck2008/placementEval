package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;
import com.agrelius.placementeval.domain.ProofUrlValidator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Evaluates verified and unverified candidate PortfolioArtifacts into a 0-to-100 portfolio score.
 */
public final class PortfolioEvaluator {

    /**
     * Evaluates all candidate portfolio artifacts after strict URL and completeness validation.
     */
    public PortfolioEvaluationSummary evaluate(List<PortfolioArtifact> artifacts)
            throws PortfolioValidationException {
        return evaluate(artifacts, Collections.emptySet());
    }

    /**
     * Overloaded evaluation factoring in target role tech-stack alignment bonus.
     */
    public PortfolioEvaluationSummary evaluate(
            List<PortfolioArtifact> artifacts,
            Set<String> targetTechStacks
    ) throws PortfolioValidationException {
        Objects.requireNonNull(artifacts, "artifacts must not be null");
        if (artifacts.isEmpty()) {
            return new PortfolioEvaluationSummary(0.0, 0, 0, Collections.emptySet(), Collections.emptyList());
        }

        HashSet<String> uniqueStacks = new HashSet<>();
        List<Double> scores = new ArrayList<>(artifacts.size());
        int verifiedCount = 0;
        double sumScores = 0.0;

        for (PortfolioArtifact artifact : artifacts) {
            artifact.validate();
            if (artifact.verifiedByEvaluator()) {
                verifiedCount++;
            }
            collectTechStacks(artifact.techStack(), uniqueStacks);
            double artifactScore = scoreSingleArtifact(artifact);
            scores.add(artifactScore);
            sumScores += artifactScore;
        }

        double averageArtifactScore = sumScores / artifacts.size();
        double breadthBonus = Math.min(5.0, Math.max(0, uniqueStacks.size() - 2) * 1.25);
        double alignmentBonus = computeAlignmentBonus(uniqueStacks, targetTechStacks);

        double totalScore = WeightedScoringEngine.clampPercentage(averageArtifactScore + breadthBonus + alignmentBonus);
        return new PortfolioEvaluationSummary(totalScore, artifacts.size(), verifiedCount, uniqueStacks, scores);
    }

    /**
     * Computes the individual 0-to-100 score for one validated PortfolioArtifact.
     */
    public double scoreSingleArtifact(PortfolioArtifact artifact) throws PortfolioValidationException {
        Objects.requireNonNull(artifact, "artifact must not be null");
        artifact.validate();

        double complexityPoints = (artifact.complexityScore() / 10.0) * 55.0;
        double repoPoints = ProofUrlValidator.isTrustedGitHost(artifact.repoUrl()) ? 15.0 : 10.0;
        double demoPoints = (artifact.liveDemoUrl() != null && !artifact.liveDemoUrl().isBlank()) ? 10.0 : 0.0;
        double evidencePoints = artifact.proofEvidence().trim().length() >= 20 ? 5.0 : 2.0;
        double verifiedPoints = artifact.verifiedByEvaluator() ? 15.0 : 0.0;

        return WeightedScoringEngine.clampPercentage(
                complexityPoints + repoPoints + demoPoints + evidencePoints + verifiedPoints
        );
    }

    private static void collectTechStacks(String rawTechStack, HashSet<String> target) {
        if (rawTechStack == null || rawTechStack.isBlank()) {
            return;
        }
        String[] tokens = rawTechStack.split(",");
        for (String token : tokens) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                target.add(trimmed);
            }
        }
    }

    private static double computeAlignmentBonus(Set<String> candidateStacks, Set<String> targetStacks) {
        if (targetStacks == null || targetStacks.isEmpty()) {
            return 0.0;
        }
        Set<String> normalizedCandidate = new HashSet<>();
        for (String stack : candidateStacks) {
            normalizedCandidate.add(stack.toLowerCase(Locale.ROOT));
        }
        int matches = 0;
        for (String req : targetStacks) {
            if (req != null && normalizedCandidate.contains(req.trim().toLowerCase(Locale.ROOT))) {
                matches++;
            }
        }
        return Math.min(5.0, matches * 1.5);
    }
}
