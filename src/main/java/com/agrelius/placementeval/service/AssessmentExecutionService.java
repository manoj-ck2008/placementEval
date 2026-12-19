package com.agrelius.placementeval.service;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.exceptions.DatabaseConnectionException;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.interfaces.PlacementRepository;
import com.agrelius.placementeval.scoring.CompositePriCalculator;
import com.agrelius.placementeval.scoring.PlacementReadinessReport;
import com.agrelius.placementeval.scoring.PortfolioEvaluator;
import com.agrelius.placementeval.scoring.RemediationAction;
import com.agrelius.placementeval.scoring.ReviewEntry;
import com.agrelius.placementeval.scoring.TopicAnalysisResult;
import com.agrelius.placementeval.scoring.TopicWeaknessAnalyzer;
import com.agrelius.placementeval.scoring.WeightedScoringEngine;
import com.agrelius.placementeval.scoring.WeightedScoringResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Coordinates blueprint loading, timed attempt grading, atomic JDBC persistence, and historical report reconstruction.
 */
public final class AssessmentExecutionService {

    /**
     * Combined result of persisting a newly submitted attempt and its full diagnostic report.
     */
    public static final class SubmittedAttemptOutcome {
        private final Attempt attempt;
        private final PlacementReadinessReport report;

        public SubmittedAttemptOutcome(Attempt attempt, PlacementReadinessReport report) {
            this.attempt = Objects.requireNonNull(attempt, "attempt must not be null");
            this.report = Objects.requireNonNull(report, "report must not be null");
        }

        public Attempt attempt() {
            return attempt;
        }

        public PlacementReadinessReport report() {
            return report;
        }
    }

    private final PlacementRepository repository;
    private final WeightedScoringEngine scoringEngine;
    private final TopicWeaknessAnalyzer topicAnalyzer;
    private final PortfolioEvaluator portfolioEvaluator;
    private final CompositePriCalculator priCalculator;

    public AssessmentExecutionService(PlacementRepository repository) {
        this(
                repository,
                new WeightedScoringEngine(),
                new TopicWeaknessAnalyzer(),
                new PortfolioEvaluator(),
                new CompositePriCalculator()
        );
    }

    public AssessmentExecutionService(
            PlacementRepository repository,
            WeightedScoringEngine scoringEngine,
            TopicWeaknessAnalyzer topicAnalyzer,
            PortfolioEvaluator portfolioEvaluator,
            CompositePriCalculator priCalculator
    ) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.scoringEngine = Objects.requireNonNull(scoringEngine, "scoringEngine must not be null");
        this.topicAnalyzer = Objects.requireNonNull(topicAnalyzer, "topicAnalyzer must not be null");
        this.portfolioEvaluator = Objects.requireNonNull(portfolioEvaluator, "portfolioEvaluator must not be null");
        this.priCalculator = Objects.requireNonNull(priCalculator, "priCalculator must not be null");
    }

    public List<AssessmentBlueprint> listPublishedBlueprints() {
        return repository.findAllBlueprints(true);
    }

    public AssessmentBlueprint findBlueprint(UUID blueprintId) {
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        return repository.findBlueprintById(blueprintId);
    }

    public List<AssessmentQuestion> loadOrderedQuestions(UUID blueprintId) {
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        return repository.findQuestionsForBlueprint(blueprintId);
    }

    public SubmittedAttemptOutcome submitAttempt(
            UUID userId,
            UUID blueprintId,
            Instant startedAt,
            Instant submittedAt,
            int elapsedSeconds,
            boolean autoSubmitted,
            List<AttemptResponse> responses
    ) throws InvalidRubricWeightException, PortfolioValidationException {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(blueprintId, "blueprintId must not be null");
        Objects.requireNonNull(startedAt, "startedAt must not be null");
        Objects.requireNonNull(responses, "responses must not be null");

        AssessmentBlueprint blueprint = repository.findBlueprintById(blueprintId);
        if (blueprint == null) {
            throw new DatabaseConnectionException("Blueprint not found: " + blueprintId);
        }
        List<AssessmentQuestion> questions = repository.findQuestionsForBlueprint(blueprintId);
        List<PortfolioArtifact> artifacts = repository.findPortfolioProjectsByUser(userId);

        UUID attemptId = UUID.randomUUID();
        Instant effectiveSubmittedAt = submittedAt != null ? submittedAt : Instant.now();

        List<AttemptResponse> normalizedResponses = new ArrayList<>(responses.size());
        for (AttemptResponse r : responses) {
            normalizedResponses.add(new AttemptResponse(
                    r.id() != null ? r.id() : UUID.randomUUID(),
                    attemptId,
                    r.questionId(),
                    r.selectedOptionId(),
                    r.rawTextAnswer(),
                    r.earnedWeight(),
                    r.maxWeight(),
                    r.timeSpentSeconds(),
                    r.flagged()
            ));
        }

        WeightedScoringResult scoringResult = scoringEngine.evaluate(attemptId, questions, normalizedResponses);
        PlacementReadinessReport report = priCalculator.calculate(
                attemptId, userId, blueprint, questions, scoringResult.evaluatedResponses(), artifacts
        );

        Attempt attempt = new Attempt(
                attemptId,
                userId,
                blueprintId,
                startedAt,
                effectiveSubmittedAt,
                Math.max(0, elapsedSeconds),
                autoSubmitted,
                report.testScorePct(),
                report.portfolioScorePct(),
                report.compositePri(),
                report.readinessBand()
        );

        List<TopicMetric> metricsList = new ArrayList<>(report.topicMetrics().values());
        Attempt persisted = repository.saveSubmittedAttempt(attempt, scoringResult.evaluatedResponses(), metricsList);
        return new SubmittedAttemptOutcome(persisted, report);
    }

    /**
     * Returns candidate attempts ordered chronologically in a TreeMap keyed by submission/start timestamp.
     */
    public TreeMap<Instant, Attempt> getChronologicalAttemptHistory(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        List<Attempt> attempts = repository.findAttemptsByUser(userId);
        TreeMap<Instant, Attempt> timeline = new TreeMap<>();
        for (Attempt attempt : attempts) {
            Instant key = attempt.submittedAt() != null ? attempt.submittedAt() : attempt.startedAt();
            while (timeline.containsKey(key)) {
                key = key.plusNanos(1);
            }
            timeline.put(key, attempt);
        }
        return timeline;
    }

    /**
     * Reconstructs a full PlacementReadinessReport from a persisted historical Attempt.
     */
    public PlacementReadinessReport reconstructReport(UUID attemptId) {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Attempt attempt = repository.findAttemptById(attemptId);
        if (attempt == null) {
            return null;
        }
        AssessmentBlueprint blueprint = repository.findBlueprintById(attempt.blueprintId());
        if (blueprint == null) {
            throw new DatabaseConnectionException("Blueprint not found for attempt: " + attempt.blueprintId());
        }

        List<AssessmentQuestion> blueprintQuestions = repository.findQuestionsForBlueprint(blueprint.id());
        List<AttemptResponse> savedResponses = repository.findResponsesByAttempt(attemptId);
        List<TopicMetric> savedMetrics = repository.findTopicMetricsByAttempt(attemptId);
        List<PortfolioArtifact> artifacts = repository.findPortfolioProjectsByUser(attempt.userId());

        List<AssessmentQuestion> reviewQuestions = selectReviewQuestions(blueprintQuestions, savedResponses);
        WeightedScoringResult scoringResult = evaluateReviewSubset(attemptId, reviewQuestions, savedResponses);

        Map<TopicDomain, TopicMetric> metricMap = new HashMap<>();
        List<TopicMetric> strengths = new ArrayList<>();
        List<TopicMetric> developing = new ArrayList<>();
        List<TopicMetric> weaknesses = new ArrayList<>();
        List<RemediationAction> remediation = new ArrayList<>();

        if (!savedMetrics.isEmpty()) {
            populateBucketsFromSavedMetrics(savedMetrics, metricMap, strengths, developing, weaknesses, remediation);
        } else if (!reviewQuestions.isEmpty()) {
            TopicAnalysisResult analysis = topicAnalyzer.analyze(attemptId, reviewQuestions, scoringResult.evaluatedResponses());
            metricMap.putAll(analysis.metricsByTopic());
            strengths.addAll(analysis.strengths());
            developing.addAll(analysis.developing());
            weaknesses.addAll(analysis.weaknesses());
            remediation.addAll(analysis.orderedRemediation());
        }

        LinkedList<ReviewEntry> enrichedReviews = new LinkedList<>();
        for (ReviewEntry entry : scoringResult.reviewEntries()) {
            TopicMetric metric = metricMap.get(entry.topicDomain());
            MasteryStatus status = metric != null ? metric.masteryStatus() : MasteryStatus.DEVELOPING;
            enrichedReviews.add(entry.withTopicMasteryStatus(status));
        }

        Set<String> techStacks = collectTechStacks(artifacts);
        boolean passed = attempt.compositePri() >= blueprint.passingPri();
        ReadinessBand band = attempt.readinessBand();
        Map<TraitAxis, Double> traitProfile = scoringResult.traitProfile();

        return new PlacementReadinessReport(
                attempt.id(),
                attempt.userId(),
                attempt.blueprintId(),
                attempt.testScorePct(),
                attempt.portfolioScorePct(),
                attempt.compositePri(),
                band,
                passed,
                metricMap,
                strengths,
                developing,
                weaknesses,
                remediation,
                traitProfile,
                techStacks,
                enrichedReviews
        );
    }

    private WeightedScoringResult evaluateReviewSubset(
            UUID attemptId,
            List<AssessmentQuestion> questions,
            List<AttemptResponse> responses
    ) {
        if (questions.isEmpty()) {
            return new WeightedScoringResult(
                    0.0,
                    0.0,
                    0.0,
                    Collections.emptyList(),
                    Collections.emptyList(),
                    Collections.emptyMap()
            );
        }
        try {
            return scoringEngine.evaluate(attemptId, questions, responses);
        } catch (InvalidRubricWeightException ex) {
            throw new DatabaseConnectionException("Unable to reconstruct review entries for attempt " + attemptId, ex);
        }
    }

    private static List<AssessmentQuestion> selectReviewQuestions(
            List<AssessmentQuestion> blueprintQuestions,
            List<AttemptResponse> savedResponses
    ) {
        if (savedResponses.isEmpty() || savedResponses.size() >= blueprintQuestions.size()) {
            return blueprintQuestions;
        }
        Set<UUID> answeredIds = new HashSet<>();
        for (AttemptResponse response : savedResponses) {
            answeredIds.add(response.questionId());
        }
        List<AssessmentQuestion> subset = new ArrayList<>();
        for (AssessmentQuestion q : blueprintQuestions) {
            if (answeredIds.contains(q.id())) {
                subset.add(q);
            }
        }
        return subset.isEmpty() ? blueprintQuestions : subset;
    }

    private static void populateBucketsFromSavedMetrics(
            List<TopicMetric> savedMetrics,
            Map<TopicDomain, TopicMetric> metricMap,
            List<TopicMetric> strengths,
            List<TopicMetric> developing,
            List<TopicMetric> weaknesses,
            List<RemediationAction> remediation
    ) {
        PriorityQueue<RemediationAction> queue = new PriorityQueue<>();
        for (TopicMetric metric : savedMetrics) {
            metricMap.put(metric.topicDomain(), metric);
            switch (metric.masteryStatus()) {
                case STRENGTH:
                    strengths.add(metric);
                    break;
                case DEVELOPING:
                    developing.add(metric);
                    break;
                case WEAKNESS:
                    weaknesses.add(metric);
                    break;
                default:
                    break;
            }
            if (metric.accuracyPct() < 75.0) {
                queue.add(new RemediationAction(
                        metric.topicDomain(),
                        metric.accuracyPct(),
                        75.0,
                        PriSynchronizer.clampPercentage(75.0 - metric.accuracyPct()),
                        metric.masteryStatus(),
                        focusForTopic(metric.topicDomain())
                ));
            }
        }
        while (!queue.isEmpty()) {
            remediation.add(queue.poll());
        }
    }

    private static Set<String> collectTechStacks(List<PortfolioArtifact> artifacts) {
        Set<String> stacks = new HashSet<>();
        for (PortfolioArtifact artifact : artifacts) {
            for (String token : artifact.techStack().split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    stacks.add(trimmed);
                }
            }
        }
        return stacks;
    }

    private static String focusForTopic(TopicDomain topic) {
        switch (topic) {
            case DSA:
                return "Practice graph shortest paths, trees/LCA, and complexity edge cases.";
            case CORE_JAVA:
                return "Drill Java 21 virtual threads, collections internals, and JDBC safety.";
            case DBMS:
                return "Focus on composite B-Tree index prefixes, MVCC isolation, and window SQL.";
            case OPERATING_SYSTEMS:
                return "Review Coffman deadlock conditions, virtual memory paging, and synchronization.";
            case SYSTEM_DESIGN:
                return "Study write-ahead buffering, connection pool sizing, and consistent hashing.";
            case WEB_BACKEND:
                return "Reinforce HTTP idempotency semantics, HikariCP diagnostics, and PBKDF2 hashing.";
            case BEHAVIORAL:
            default:
                return "Apply ownership, reproducible root-cause debugging, and collaborative trade-offs.";
        }
    }
}
