package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.Attempt;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TopicMetric;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Orchestrates test evaluation, topic weakness diagnostics, and portfolio scoring into
 * a final immutable PlacementReadinessReport.
 */
public final class CompositePriCalculator {

    private final WeightedScoringEngine scoringEngine;
    private final TopicWeaknessAnalyzer topicAnalyzer;
    private final PortfolioEvaluator portfolioEvaluator;

    public CompositePriCalculator() {
        this(new WeightedScoringEngine(), new TopicWeaknessAnalyzer(), new PortfolioEvaluator());
    }

    public CompositePriCalculator(
            WeightedScoringEngine scoringEngine,
            TopicWeaknessAnalyzer topicAnalyzer,
            PortfolioEvaluator portfolioEvaluator
    ) {
        this.scoringEngine = Objects.requireNonNull(scoringEngine, "scoringEngine must not be null");
        this.topicAnalyzer = Objects.requireNonNull(topicAnalyzer, "topicAnalyzer must not be null");
        this.portfolioEvaluator = Objects.requireNonNull(portfolioEvaluator, "portfolioEvaluator must not be null");
    }

    /**
     * Overloaded calculation entry point for an existing Attempt record.
     */
    public PlacementReadinessReport calculate(
            Attempt attempt,
            AssessmentBlueprint blueprint,
            List<AssessmentQuestion> questions,
            List<AttemptResponse> responses,
            List<PortfolioArtifact> artifacts
    ) throws InvalidRubricWeightException, PortfolioValidationException {
        Objects.requireNonNull(attempt, "attempt must not be null");
        return calculate(attempt.id(), attempt.userId(), blueprint, questions, responses, artifacts);
    }

    /**
     * Evaluates an assessment attempt and candidate portfolio into a PlacementReadinessReport.
     */
    public PlacementReadinessReport calculate(
            UUID attemptId,
            UUID userId,
            AssessmentBlueprint blueprint,
            List<AssessmentQuestion> questions,
            List<AttemptResponse> responses,
            List<PortfolioArtifact> artifacts
    ) throws InvalidRubricWeightException, PortfolioValidationException {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(blueprint, "blueprint must not be null");
        validateBlueprintWeights(blueprint);

        WeightedScoringResult scoringResult = scoringEngine.evaluate(attemptId, questions, responses);
        TopicAnalysisResult topicAnalysis = topicAnalyzer.analyze(attemptId, questions, scoringResult.evaluatedResponses());
        PortfolioEvaluationSummary portfolioSummary = portfolioEvaluator.evaluate(artifacts);

        double rawPri = (scoringResult.testScorePct() * blueprint.testWeightPct() / 100.0)
                + (portfolioSummary.portfolioScorePct() * blueprint.portfolioWeightPct() / 100.0);
        double compositePri = WeightedScoringEngine.clampPercentage(rawPri);
        ReadinessBand band = ReadinessBand.fromPri(compositePri);
        boolean passed = compositePri >= blueprint.passingPri();

        LinkedList<ReviewEntry> enrichedReviews = new LinkedList<>();
        for (ReviewEntry entry : scoringResult.reviewEntries()) {
            TopicMetric metric = topicAnalysis.metricsByTopic().get(entry.topicDomain());
            MasteryStatus status = metric != null ? metric.masteryStatus() : MasteryStatus.DEVELOPING;
            enrichedReviews.add(entry.withTopicMasteryStatus(status));
        }

        return new PlacementReadinessReport(
                attemptId,
                userId,
                blueprint.id(),
                scoringResult.testScorePct(),
                portfolioSummary.portfolioScorePct(),
                compositePri,
                band,
                passed,
                topicAnalysis.metricsByTopic(),
                topicAnalysis.strengths(),
                topicAnalysis.developing(),
                topicAnalysis.weaknesses(),
                topicAnalysis.orderedRemediation(),
                scoringResult.traitProfile(),
                portfolioSummary.uniqueTechStacks(),
                enrichedReviews
        );
    }

    private static void validateBlueprintWeights(AssessmentBlueprint blueprint) throws InvalidRubricWeightException {
        double sum = blueprint.testWeightPct() + blueprint.portfolioWeightPct();
        if (Math.abs(sum - 100.0) > 0.01) {
            throw new InvalidRubricWeightException(
                    "Blueprint test and portfolio weights must sum to 100.0, found: " + sum
            );
        }
    }
}
