package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;

/**
 * Candidate-submitted proof-of-work project entry aligned with the portfolio_projects table.
 */
public final class PortfolioArtifact {

    private final UUID id;
    private final UUID userId;
    private final String title;
    private final ProjectType projectType;
    private final String techStack;
    private final String summary;
    private final String repoUrl;
    private final String liveDemoUrl;
    private final String proofEvidence;
    private final int complexityScore;
    private final boolean verifiedByEvaluator;
    private final double computedScore;
    private final Instant createdAt;

    public PortfolioArtifact(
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
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.projectType = Objects.requireNonNull(projectType, "projectType must not be null");
        this.techStack = Objects.requireNonNull(techStack, "techStack must not be null");
        this.summary = Objects.requireNonNull(summary, "summary must not be null");
        this.repoUrl = Objects.requireNonNull(repoUrl, "repoUrl must not be null");
        this.liveDemoUrl = liveDemoUrl;
        this.proofEvidence = Objects.requireNonNull(proofEvidence, "proofEvidence must not be null");
        if (complexityScore < 1 || complexityScore > 10) {
            throw new IllegalArgumentException("complexityScore must be in [1, 10]: " + complexityScore);
        }
        this.complexityScore = complexityScore;
        this.verifiedByEvaluator = verifiedByEvaluator;
        this.computedScore = computedScore;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String title() {
        return title;
    }

    public ProjectType projectType() {
        return projectType;
    }

    public String techStack() {
        return techStack;
    }

    public String summary() {
        return summary;
    }

    public String repoUrl() {
        return repoUrl;
    }

    public String liveDemoUrl() {
        return liveDemoUrl;
    }

    public String proofEvidence() {
        return proofEvidence;
    }

    public int complexityScore() {
        return complexityScore;
    }

    public boolean verifiedByEvaluator() {
        return verifiedByEvaluator;
    }

    public double computedScore() {
        return computedScore;
    }

    public Instant createdAt() {
        return createdAt;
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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PortfolioArtifact)) {
            return false;
        }
        PortfolioArtifact that = (PortfolioArtifact) other;
        return complexityScore == that.complexityScore
                && verifiedByEvaluator == that.verifiedByEvaluator
                && Double.compare(computedScore, that.computedScore) == 0
                && Objects.equals(id, that.id)
                && Objects.equals(userId, that.userId)
                && Objects.equals(title, that.title)
                && projectType == that.projectType
                && Objects.equals(techStack, that.techStack)
                && Objects.equals(summary, that.summary)
                && Objects.equals(repoUrl, that.repoUrl)
                && Objects.equals(liveDemoUrl, that.liveDemoUrl)
                && Objects.equals(proofEvidence, that.proofEvidence)
                && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, userId, title, projectType, techStack, summary, repoUrl,
                liveDemoUrl, proofEvidence, complexityScore, verifiedByEvaluator, computedScore, createdAt);
    }

    @Override
    public String toString() {
        return "PortfolioArtifact[id=" + id + ", title=" + title + ", verified=" + verifiedByEvaluator + "]";
    }
}
