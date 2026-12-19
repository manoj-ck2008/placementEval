package com.agrelius.placementeval.service;

import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.domain.PortfolioValidationException;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.persistence.CompanyRoleMatch;
import com.agrelius.placementeval.persistence.LeaderboardEntry;
import com.agrelius.placementeval.persistence.PlacementRepository;
import com.agrelius.placementeval.persistence.TopicCutoffGap;
import com.agrelius.placementeval.scoring.PortfolioEvaluationSummary;
import com.agrelius.placementeval.scoring.PortfolioEvaluator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Coordinates Candidate portfolio CRUD, PRI recalculation, SQL company cutoff matching, and batch leaderboard.
 */
public final class CareerAndPortfolioService {

    private static final double WITHIN_REACH_MAX_DEFICIT_PCT = 15.0;

    /**
     * Categorized company role match entry paired with actionable preparation guidance.
     */
    public static final class CompanyRecommendation {
        private final CompanyRoleMatch match;
        private final MatchBucket bucket;
        private final List<String> actionItems;

        public CompanyRecommendation(
                CompanyRoleMatch match,
                MatchBucket bucket,
                List<String> actionItems
        ) {
            this.match = Objects.requireNonNull(match, "match must not be null");
            this.bucket = Objects.requireNonNull(bucket, "bucket must not be null");
            this.actionItems = actionItems != null
                    ? java.util.Collections.unmodifiableList(new ArrayList<>(actionItems))
                    : java.util.Collections.emptyList();
        }

        public CompanyRoleMatch match() {
            return match;
        }

        public MatchBucket bucket() {
            return bucket;
        }

        public List<String> actionItems() {
            return actionItems;
        }
    }

    /**
     * Eligibility tiers for Company Cutoff Matcher views.
     */
    public enum MatchBucket {
        ELIGIBLE_NOW,
        WITHIN_REACH,
        TARGET_ROADMAP
    }

    /**
     * Aggregated company cutoff matching dashboard grouped into the 3 eligibility buckets.
     */
    public static final class CompanyEligibilityDashboard {
        private final List<CompanyRecommendation> eligibleNow;
        private final List<CompanyRecommendation> withinReach;
        private final List<CompanyRecommendation> targetRoadmap;

        public CompanyEligibilityDashboard(
                List<CompanyRecommendation> eligibleNow,
                List<CompanyRecommendation> withinReach,
                List<CompanyRecommendation> targetRoadmap
        ) {
            this.eligibleNow = eligibleNow != null
                    ? java.util.Collections.unmodifiableList(new ArrayList<>(eligibleNow))
                    : java.util.Collections.emptyList();
            this.withinReach = withinReach != null
                    ? java.util.Collections.unmodifiableList(new ArrayList<>(withinReach))
                    : java.util.Collections.emptyList();
            this.targetRoadmap = targetRoadmap != null
                    ? java.util.Collections.unmodifiableList(new ArrayList<>(targetRoadmap))
                    : java.util.Collections.emptyList();
        }

        public List<CompanyRecommendation> eligibleNow() {
            return eligibleNow;
        }

        public List<CompanyRecommendation> withinReach() {
            return withinReach;
        }

        public List<CompanyRecommendation> targetRoadmap() {
            return targetRoadmap;
        }
    }

    private final PlacementRepository repository;
    private final PortfolioEvaluator portfolioEvaluator;

    public CareerAndPortfolioService(PlacementRepository repository) {
        this(repository, new PortfolioEvaluator());
    }

    public CareerAndPortfolioService(PlacementRepository repository, PortfolioEvaluator portfolioEvaluator) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.portfolioEvaluator = Objects.requireNonNull(portfolioEvaluator, "portfolioEvaluator must not be null");
    }

    public List<PortfolioArtifact> listPortfolioArtifacts(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return repository.findPortfolioProjectsByUser(userId);
    }

    public PortfolioEvaluationSummary evaluateCandidatePortfolio(UUID userId) throws PortfolioValidationException {
        Objects.requireNonNull(userId, "userId must not be null");
        List<PortfolioArtifact> artifacts = repository.findPortfolioProjectsByUser(userId);
        return portfolioEvaluator.evaluate(artifacts);
    }

    public PortfolioArtifact addPortfolioArtifact(
            UUID userId,
            String title,
            ProjectType projectType,
            String techStack,
            String summary,
            String repoUrl,
            String liveDemoUrl,
            String proofEvidence,
            int complexityScore
    ) throws PortfolioValidationException {
        Objects.requireNonNull(userId, "userId must not be null");
        String normalizedLiveDemo = (liveDemoUrl == null || liveDemoUrl.isBlank()) ? null : liveDemoUrl.trim();
        PortfolioArtifact draft = new PortfolioArtifact(
                UUID.randomUUID(),
                userId,
                title,
                projectType,
                techStack,
                summary,
                repoUrl,
                normalizedLiveDemo,
                proofEvidence,
                complexityScore,
                false,
                0.0,
                Instant.now()
        );
        draft.validate();
        double computed = portfolioEvaluator.scoreSingleArtifact(draft);
        PortfolioArtifact ready = new PortfolioArtifact(
                draft.id(),
                draft.userId(),
                draft.title().trim(),
                draft.projectType(),
                draft.techStack().trim(),
                draft.summary().trim(),
                draft.repoUrl().trim(),
                normalizedLiveDemo,
                draft.proofEvidence().trim(),
                draft.complexityScore(),
                false,
                computed,
                draft.createdAt()
        );
        PortfolioArtifact persisted = repository.createPortfolioProject(ready);
        PriSynchronizer.recalculateLatestAttemptPri(repository, portfolioEvaluator, userId);
        return persisted;
    }

    public PortfolioArtifact updatePortfolioArtifact(PortfolioArtifact updated) throws PortfolioValidationException {
        Objects.requireNonNull(updated, "updated must not be null");
        updated.validate();
        double computed = portfolioEvaluator.scoreSingleArtifact(updated);
        String normalizedLiveDemo = (updated.liveDemoUrl() == null || updated.liveDemoUrl().isBlank())
                ? null
                : updated.liveDemoUrl().trim();
        PortfolioArtifact ready = new PortfolioArtifact(
                updated.id(),
                updated.userId(),
                updated.title().trim(),
                updated.projectType(),
                updated.techStack().trim(),
                updated.summary().trim(),
                updated.repoUrl().trim(),
                normalizedLiveDemo,
                updated.proofEvidence().trim(),
                updated.complexityScore(),
                updated.verifiedByEvaluator(),
                computed,
                updated.createdAt()
        );
        PortfolioArtifact persisted = repository.updatePortfolioProject(ready);
        PriSynchronizer.recalculateLatestAttemptPri(repository, portfolioEvaluator, ready.userId());
        return persisted;
    }

    public boolean deletePortfolioArtifact(UUID userId, UUID projectId) throws PortfolioValidationException {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(projectId, "projectId must not be null");
        boolean deleted = repository.deletePortfolioProject(projectId);
        if (deleted) {
            PriSynchronizer.recalculateLatestAttemptPri(repository, portfolioEvaluator, userId);
        }
        return deleted;
    }

    public CompanyEligibilityDashboard evaluateCompanyMatches(UUID userId, UUID attemptId) {
        Objects.requireNonNull(userId, "userId must not be null");
        List<CompanyRoleMatch> rawMatches = repository.evaluateCompanyCutoffsForUser(userId, attemptId);

        List<CompanyRecommendation> eligible = new ArrayList<>();
        List<CompanyRecommendation> withinReach = new ArrayList<>();
        List<CompanyRecommendation> targetRoadmap = new ArrayList<>();

        for (CompanyRoleMatch match : rawMatches) {
            MatchBucket bucket = classifyMatch(match);
            List<String> actions = buildActionItems(match);
            CompanyRecommendation rec = new CompanyRecommendation(match, bucket, actions);
            switch (bucket) {
                case ELIGIBLE_NOW:
                    eligible.add(rec);
                    break;
                case WITHIN_REACH:
                    withinReach.add(rec);
                    break;
                case TARGET_ROADMAP:
                    targetRoadmap.add(rec);
                    break;
                default:
                    break;
            }
        }

        Comparator<CompanyRecommendation> byLowestDeficit = new RecommendationComparator();
        Collections.sort(eligible, byLowestDeficit);
        Collections.sort(withinReach, byLowestDeficit);
        Collections.sort(targetRoadmap, byLowestDeficit);

        return new CompanyEligibilityDashboard(eligible, withinReach, targetRoadmap);
    }

    public TreeSet<LeaderboardEntry> getBatchLeaderboard(String batchCode) {
        return new TreeSet<>(repository.findBatchLeaderboard(batchCode));
    }

    private static MatchBucket classifyMatch(CompanyRoleMatch match) {
        if (match.eligibleNow()) {
            return MatchBucket.ELIGIBLE_NOW;
        }
        if (match.cgpaGap() <= 0.0001 && match.maxOverallDeficitPct() <= WITHIN_REACH_MAX_DEFICIT_PCT) {
            return MatchBucket.WITHIN_REACH;
        }
        return MatchBucket.TARGET_ROADMAP;
    }

    private static List<String> buildActionItems(CompanyRoleMatch match) {
        List<String> items = new ArrayList<>();
        if (match.priGap() > 0.0001) {
            items.add(String.format("Raise composite PRI by %.1f points to reach %.1f.",
                    match.priGap(), match.role().minPri()));
        }
        if (match.cgpaGap() > 0.0001) {
            items.add(String.format("CGPA requirement is %.2f (current %.2f).",
                    match.role().minCgpa(), match.candidateCgpa()));
        }
        for (TopicCutoffGap gap : match.topicGaps()) {
            if (!gap.met()) {
                items.add(String.format("Improve %s accuracy by %.1f%% (target %.1f%%).",
                        gap.topicDomain().displayName(), gap.deficitPct(), gap.minTopicPct()));
            }
        }
        if (!match.preferredProjectMatched()) {
            items.add("Add a verified " + match.role().preferredProjectType().displayName()
                    + " portfolio project using " + match.role().requiredStack() + ".");
        }
        if (!match.role().recommendedCourses().isBlank()) {
            items.add("Recommended prep: " + match.role().recommendedCourses());
        }
        return items;
    }

    private static final class RecommendationComparator implements Comparator<CompanyRecommendation> {
        @Override
        public int compare(CompanyRecommendation left, CompanyRecommendation right) {
            int cmp = Double.compare(left.match().maxOverallDeficitPct(), right.match().maxOverallDeficitPct());
            if (cmp != 0) {
                return cmp;
            }
            cmp = Double.compare(left.match().cgpaGap(), right.match().cgpaGap());
            if (cmp != 0) {
                return cmp;
            }
            cmp = left.match().company().name().compareTo(right.match().company().name());
            if (cmp != 0) {
                return cmp;
            }
            return left.match().role().roleTitle().compareTo(right.match().role().roleTitle());
        }
    }
}
