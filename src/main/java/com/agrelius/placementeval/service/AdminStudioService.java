package com.agrelius.placementeval.service;

import com.agrelius.placementeval.auth.SessionContext;
import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Company;
import com.agrelius.placementeval.domain.CompanyRole;
import com.agrelius.placementeval.domain.DatabaseConnectionException;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.persistence.CohortTopicWeakness;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.persistence.PlacementRepository;
import com.agrelius.placementeval.scoring.PortfolioEvaluator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Evaluator-guarded Admin Studio orchestration service for catalog CRUD, portfolio verification, and cohort analytics.
 */
public final class AdminStudioService {

    /**
     * Aggregated cohort metrics for the Evaluator Analytics dashboard.
     */
    public static final class CohortAnalyticsSummary {
        private final String batchCode;
        private final int candidateCount;
        private final double averagePri;
        private final Map<ReadinessBand, Integer> bandDistribution;
        private final List<CohortTopicWeakness> topicHeatmap;

        public CohortAnalyticsSummary(
                String batchCode,
                int candidateCount,
                double averagePri,
                Map<ReadinessBand, Integer> bandDistribution,
                List<CohortTopicWeakness> topicHeatmap
        ) {
            this.batchCode = batchCode;
            this.candidateCount = candidateCount;
            this.averagePri = averagePri;
            this.bandDistribution = bandDistribution != null
                    ? java.util.Collections.unmodifiableMap(new java.util.HashMap<>(bandDistribution))
                    : java.util.Collections.emptyMap();
            this.topicHeatmap = topicHeatmap != null
                    ? java.util.Collections.unmodifiableList(new java.util.ArrayList<>(topicHeatmap))
                    : java.util.Collections.emptyList();
        }

        public String batchCode() {
            return batchCode;
        }

        public int candidateCount() {
            return candidateCount;
        }

        public double averagePri() {
            return averagePri;
        }

        public Map<ReadinessBand, Integer> bandDistribution() {
            return bandDistribution;
        }

        public List<CohortTopicWeakness> topicHeatmap() {
            return topicHeatmap;
        }
    }

    private final PlacementRepository repository;
    private final SessionContext sessionContext;
    private final PortfolioEvaluator portfolioEvaluator;

    public AdminStudioService(PlacementRepository repository, SessionContext sessionContext) {
        this(repository, sessionContext, new PortfolioEvaluator());
    }

    public AdminStudioService(
            PlacementRepository repository,
            SessionContext sessionContext,
            PortfolioEvaluator portfolioEvaluator
    ) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext must not be null");
        this.portfolioEvaluator = Objects.requireNonNull(portfolioEvaluator, "portfolioEvaluator must not be null");
    }

    // Question Bank CRUD
    public List<AssessmentQuestion> listQuestions(QuestionType typeFilter, TopicDomain topicFilter, Boolean activeFilter) {
        sessionContext.requireEvaluator();
        return repository.findQuestions(typeFilter, topicFilter, activeFilter);
    }

    public AssessmentQuestion createQuestion(AssessmentQuestion question) {
        sessionContext.requireEvaluator();
        return repository.createQuestion(question);
    }

    public AssessmentQuestion updateQuestion(AssessmentQuestion question) {
        sessionContext.requireEvaluator();
        return repository.updateQuestion(question);
    }

    public void setQuestionActive(UUID questionId, boolean active) {
        sessionContext.requireEvaluator();
        repository.setQuestionActive(questionId, active);
    }

    public boolean deleteQuestion(UUID questionId) {
        sessionContext.requireEvaluator();
        return repository.deleteQuestion(questionId);
    }

    // Blueprints CRUD
    public List<AssessmentBlueprint> listAllBlueprints() {
        sessionContext.requireEvaluator();
        return repository.findAllBlueprints(false);
    }

    public AssessmentBlueprint createBlueprint(AssessmentBlueprint blueprint) {
        sessionContext.requireEvaluator();
        return repository.createBlueprint(blueprint);
    }

    public AssessmentBlueprint updateBlueprint(AssessmentBlueprint blueprint) {
        sessionContext.requireEvaluator();
        return repository.updateBlueprint(blueprint);
    }

    public boolean deleteBlueprint(UUID blueprintId) {
        sessionContext.requireEvaluator();
        return repository.deleteBlueprint(blueprintId);
    }

    // Companies & Roles CRUD
    public List<Company> listCompanies() {
        sessionContext.requireEvaluator();
        return repository.findAllCompanies();
    }

    public Company createCompany(Company company) {
        sessionContext.requireEvaluator();
        return repository.createCompany(company);
    }

    public Company updateCompany(Company company) {
        sessionContext.requireEvaluator();
        return repository.updateCompany(company);
    }

    public boolean deleteCompany(UUID companyId) {
        sessionContext.requireEvaluator();
        return repository.deleteCompany(companyId);
    }

    public List<CompanyRole> listAllRoles() {
        sessionContext.requireEvaluator();
        return repository.findAllCompanyRoles();
    }

    public CompanyRole createCompanyRole(CompanyRole role) {
        sessionContext.requireEvaluator();
        return repository.createCompanyRole(role);
    }

    public CompanyRole updateCompanyRole(CompanyRole role) {
        sessionContext.requireEvaluator();
        return repository.updateCompanyRole(role);
    }

    public boolean deleteCompanyRole(UUID roleId) {
        sessionContext.requireEvaluator();
        return repository.deleteCompanyRole(roleId);
    }

    // Portfolio Verification
    public List<PortfolioArtifact> listAllPortfolioArtifacts() {
        sessionContext.requireEvaluator();
        return repository.findAllPortfolioProjects();
    }

    public void setPortfolioVerified(UUID projectId, boolean verified) throws PortfolioValidationException {
        sessionContext.requireEvaluator();
        Objects.requireNonNull(projectId, "projectId must not be null");
        PortfolioArtifact existing = repository.findPortfolioProjectById(projectId);
        if (existing == null) {
            throw new DatabaseConnectionException("Portfolio project not found: " + projectId);
        }
        repository.setPortfolioProjectVerified(projectId, verified);
        PortfolioArtifact refreshed = repository.findPortfolioProjectById(projectId);
        if (refreshed == null) {
            refreshed = existing;
        }
        double recomputed = portfolioEvaluator.scoreSingleArtifact(refreshed);
        repository.updatePortfolioProject(new PortfolioArtifact(
                refreshed.id(),
                refreshed.userId(),
                refreshed.title(),
                refreshed.projectType(),
                refreshed.techStack(),
                refreshed.summary(),
                refreshed.repoUrl(),
                refreshed.liveDemoUrl(),
                refreshed.proofEvidence(),
                refreshed.complexityScore(),
                verified,
                recomputed,
                refreshed.createdAt()
        ));
        PriSynchronizer.recalculateLatestAttemptPri(repository, portfolioEvaluator, existing.userId());
    }

    // Cohort Analytics
    public List<String> listDistinctBatches() {
        sessionContext.requireEvaluator();
        java.util.TreeSet<String> batches = new java.util.TreeSet<>();
        for (LeaderboardEntry entry : repository.findBatchLeaderboard(null)) {
            if (entry.batchCode() != null && !entry.batchCode().isBlank()) {
                batches.add(entry.batchCode());
            }
        }
        for (CohortTopicWeakness w : repository.findCohortTopicWeakness(null)) {
            if (w.batchCode() != null && !w.batchCode().isBlank()) {
                batches.add(w.batchCode());
            }
        }
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(batches));
    }

    public List<CohortTopicWeakness> getCohortWeaknessHeatmap(String batchCode) {
        sessionContext.requireEvaluator();
        return repository.findCohortTopicWeakness(batchCode);
    }

    public CohortAnalyticsSummary getCohortAnalyticsSummary(String batchCode) {
        sessionContext.requireEvaluator();
        List<LeaderboardEntry> entries = repository.findBatchLeaderboard(batchCode);
        List<CohortTopicWeakness> heatmap = repository.findCohortTopicWeakness(batchCode);

        Map<ReadinessBand, Integer> bandCounts = new java.util.HashMap<>();
        for (ReadinessBand band : ReadinessBand.values()) {
            bandCounts.put(band, 0);
        }

        double priSum = 0.0;
        for (LeaderboardEntry entry : entries) {
            priSum += entry.compositePri();
            ReadinessBand band = entry.readinessBand();
            Integer prev = bandCounts.get(band);
            bandCounts.put(band, (prev != null ? prev : 0) + 1);
        }
        double avgPri = entries.isEmpty() ? 0.0 : PriSynchronizer.clampPercentage(priSum / entries.size());
        return new CohortAnalyticsSummary(batchCode, entries.size(), avgPri, bandCounts, heatmap);
    }
}
