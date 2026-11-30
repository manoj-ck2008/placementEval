package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Candidate-submitted proof-of-work project entry aligned with the portfolio_projects table.
 */
public record PortfolioArtifact(
        UUID id,
        UUID userId,
        String title,
        ProjectType projectType,
        String techStack,
        String summary,
        String repoUrl,
        String liveDemoUrl,
        String proofEvidence,
        int complexityScore,
        boolean verifiedByEvaluator,
        double computedScore,
        Instant createdAt
) {
    public PortfolioArtifact {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(projectType, "projectType must not be null");
        Objects.requireNonNull(techStack, "techStack must not be null");
        Objects.requireNonNull(summary, "summary must not be null");
        Objects.requireNonNull(repoUrl, "repoUrl must not be null");
        Objects.requireNonNull(proofEvidence, "proofEvidence must not be null");
        if (complexityScore < 1 || complexityScore > 10) {
            throw new IllegalArgumentException("complexityScore must be in [1, 10]: " + complexityScore);
        }
        createdAt = createdAt != null ? createdAt : Instant.now();
    }

    /**
     * Validates text completeness and repository/live demo URL formats.
     */
    public void validate() throws PortfolioValidationException {
        if (title.isBlank()) {
            throw new PortfolioValidationException("Project title is required.");
        }
        if (techStack.isBlank()) {
            throw new PortfolioValidationException("Tech stack is required.");
        }
        if (summary.isBlank()) {
            throw new PortfolioValidationException("Project summary is required.");
        }
        if (proofEvidence.isBlank()) {
            throw new PortfolioValidationException("Proof evidence notes are required.");
        }
        ProofUrlValidator.validateRepositoryUrl(repoUrl);
        ProofUrlValidator.validateOptionalLiveDemoUrl(liveDemoUrl);
    }
}
