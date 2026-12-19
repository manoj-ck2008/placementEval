package com.agrelius.placementeval.scoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrelius.placementeval.domain.AssessmentBlueprint;
import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.domain.BehavioralScenarioQuestion;
import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.FillInBlankQuestion;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.domain.LikertAgreementQuestion;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.MultipleChoiceQuestion;
import com.agrelius.placementeval.domain.PersonalityTraitQuestion;
import com.agrelius.placementeval.domain.PortfolioArtifact;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;
import com.agrelius.placementeval.domain.ProjectType;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.ReadinessBand;
import com.agrelius.placementeval.domain.TechStackCaseQuestion;
import com.agrelius.placementeval.domain.TopicDomain;
import com.agrelius.placementeval.domain.TopicMetric;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.domain.TrueFalseQuestion;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.agrelius.placementeval.collections.SolutionReviewFilter;

class WeightedScoringAndCompositePriTest {

    @Test
    void weightedScoringEngineEvaluatesAllSevenQuestionTypesWithNegativeMarkingAndClamping() throws Exception {
        UUID attemptId = UUID.randomUUID();
        List<AssessmentQuestion> questions = buildSevenFormatSampleQuestions();

        // Answer Q1 (MCQ) right, Q2 (TF) wrong (-penalty), Q3 (FIB) fuzzy right,
        // Q4 (Likert) 0.85, Q5 (Trait) 1.0, Q6 (Scenario) 0.40, Q7 (TechCase) 0.35
        List<AttemptResponse> responses = List.of(
                response(attemptId, questions.get(0), questions.get(0).options().get(1).id(), null, false),
                response(attemptId, questions.get(1), questions.get(1).options().get(0).id(), null, true),
                response(attemptId, questions.get(2), null, "  prepared statement ", false),
                response(attemptId, questions.get(3), questions.get(3).options().get(0).id(), null, false),
                response(attemptId, questions.get(4), questions.get(4).options().get(0).id(), null, false),
                response(attemptId, questions.get(5), questions.get(5).options().get(0).id(), null, true),
                response(attemptId, questions.get(6), questions.get(6).options().get(0).id(), null, false)
        );

        WeightedScoringEngine engine = new WeightedScoringEngine();
        WeightedScoringResult result = engine.evaluate(attemptId, questions, responses);

        // Max weights: 5.0 + 3.0 + 5.0 + 2.5 + 3.75 + 6.0 + 7.5 = 32.75
        // Earned: 5.0 - 0.75 + 5.0 + 2.125 + 3.75 + 2.4 + 2.625 = 20.15
        assertEquals(32.75, result.totalMaxWeight(), 1e-3);
        assertEquals(20.15, result.totalEarnedWeight(), 1e-3);
        assertEquals(61.53, result.testScorePct(), 0.05);
        assertEquals(7, result.evaluatedResponses().size());
        assertEquals(7, result.reviewEntries().size());

        // Trait axes aggregated from Likert, PersonalityTrait, BehavioralScenario
        assertEquals(85.0, result.traitProfile().get(TraitAxis.ANALYTICAL_RIGOR), 0.1);
        assertEquals(100.0, result.traitProfile().get(TraitAxis.OWNERSHIP), 0.1);
        assertEquals(40.0, result.traitProfile().get(TraitAxis.COLLABORATION), 0.1);
    }

    @Test
    void negativeTotalScoreClampsCleanlyToZeroPercent() throws Exception {
        UUID attemptId = UUID.randomUUID();
        UUID qId = UUID.randomUUID();
        UUID wrongOpt = UUID.randomUUID();
        UUID rightOpt = UUID.randomUUID();

        AssessmentQuestion hardMcq = new MultipleChoiceQuestion(
                qId, TopicDomain.DSA, "Graphs", DifficultyTier.HARD,
                4.0, 2.0, "Hard question", "Explanation",
                List.of(
                        new QuestionOption(wrongOpt, qId, "A", "Wrong", 0.0, null, false, 1),
                        new QuestionOption(rightOpt, qId, "B", "Right", 1.0, null, true, 2)
                )
        );

        WeightedScoringEngine engine = new WeightedScoringEngine();
        WeightedScoringResult result = engine.evaluate(
                attemptId,
                List.of(hardMcq),
                List.of(response(attemptId, hardMcq, wrongOpt, null, false))
        );

        assertEquals(-3.0, result.totalEarnedWeight(), 1e-6);
        assertEquals(0.0, result.testScorePct(), 1e-6);
        assertThrows(InvalidRubricWeightException.class, () -> engine.evaluate(attemptId, List.of(), List.of()));
    }

    @Test
    void topicWeaknessAnalyzerClassifiesBucketsAndOrdersPriorityQueueByLargestDeficit() throws Exception {
        UUID attemptId = UUID.randomUUID();
        List<AssessmentQuestion> questions = buildSevenFormatSampleQuestions();
        // DSA (Q1) = 100% -> STRENGTH
        // CORE_JAVA (Q3) = 100% -> STRENGTH
        // OPERATING_SYSTEMS (Q2) = -0.75 / 3.0 -> 0% -> WEAKNESS
        // SYSTEM_DESIGN (Q7) = 2.625 / 7.5 = 35% -> WEAKNESS
        // BEHAVIORAL (Q4+Q5+Q6) = (2.125 + 3.75 + 2.4) / 12.25 = 67.55% -> DEVELOPING
        List<AttemptResponse> responses = List.of(
                response(attemptId, questions.get(0), questions.get(0).options().get(1).id(), null, false),
                response(attemptId, questions.get(1), questions.get(1).options().get(0).id(), null, true),
                response(attemptId, questions.get(2), null, "PreparedStatement", false),
                response(attemptId, questions.get(3), questions.get(3).options().get(0).id(), null, false),
                response(attemptId, questions.get(4), questions.get(4).options().get(0).id(), null, false),
                response(attemptId, questions.get(5), questions.get(5).options().get(0).id(), null, true),
                response(attemptId, questions.get(6), questions.get(6).options().get(0).id(), null, false)
        );

        WeightedScoringResult scored = new WeightedScoringEngine().evaluate(attemptId, questions, responses);
        TopicWeaknessAnalyzer analyzer = new TopicWeaknessAnalyzer();
        TopicAnalysisResult analysis = analyzer.analyze(attemptId, questions, scored.evaluatedResponses());

        assertEquals(MasteryStatus.STRENGTH, analysis.metricsByTopic().get(TopicDomain.DSA).masteryStatus());
        assertEquals(MasteryStatus.STRENGTH, analysis.metricsByTopic().get(TopicDomain.CORE_JAVA).masteryStatus());
        assertEquals(MasteryStatus.DEVELOPING, analysis.metricsByTopic().get(TopicDomain.BEHAVIORAL).masteryStatus());
        assertEquals(MasteryStatus.WEAKNESS, analysis.metricsByTopic().get(TopicDomain.SYSTEM_DESIGN).masteryStatus());
        assertEquals(MasteryStatus.WEAKNESS, analysis.metricsByTopic().get(TopicDomain.OPERATING_SYSTEMS).masteryStatus());

        assertEquals(2, analysis.strengths().size());
        assertEquals(1, analysis.developing().size());
        assertEquals(2, analysis.weaknesses().size());

        PriorityQueue<RemediationAction> queue = analysis.remediationQueue();
        assertEquals(3, queue.size()); // 2 weaknesses + 1 developing (< 75%)
        assertEquals(TopicDomain.OPERATING_SYSTEMS, queue.poll().topicDomain());
        assertEquals(TopicDomain.SYSTEM_DESIGN, queue.poll().topicDomain());
        assertEquals(TopicDomain.BEHAVIORAL, queue.poll().topicDomain());
    }

    @Test
    void portfolioEvaluatorAndCompositePriCalculatorProduceImmutableFinalReport() throws Exception {
        assertTrue(Modifier.isFinal(PlacementReadinessReport.class.getModifiers()));

        UUID userId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();
        List<AssessmentQuestion> questions = buildSevenFormatSampleQuestions();
        List<AttemptResponse> responses = List.of(
                response(attemptId, questions.get(0), questions.get(0).options().get(1).id(), null, false),
                response(attemptId, questions.get(1), questions.get(1).options().get(0).id(), null, true),
                response(attemptId, questions.get(2), null, "PreparedStatement", false),
                response(attemptId, questions.get(3), questions.get(3).options().get(0).id(), null, false),
                response(attemptId, questions.get(4), questions.get(4).options().get(0).id(), null, false),
                response(attemptId, questions.get(5), questions.get(5).options().get(0).id(), null, true),
                response(attemptId, questions.get(6), questions.get(6).options().get(0).id(), null, false)
        );

        List<PortfolioArtifact> artifacts = List.of(
                new PortfolioArtifact(
                        UUID.randomUUID(), userId, "Ledger Engine", ProjectType.BACKEND_API,
                        "Java 21, PostgreSQL, Redis", "Double-entry payment ledger",
                        "https://github.com/aarav/ledger", "https://ledger.agrelius.dev",
                        "Load-tested at 1,800 TPS with zero drift.", 9, true, 0.0, Instant.now()
                ),
                new PortfolioArtifact(
                        UUID.randomUUID(), userId, "Meridian FX", ProjectType.DESKTOP_NATIVE,
                        "JavaFX 21, JDBC, H2", "Desktop assessment suite",
                        "https://github.com/aarav/meridian-fx", null,
                        "42 JUnit 5 tests passing locally.", 8, false, 0.0, Instant.now()
                )
        );

        PortfolioEvaluator portfolioEvaluator = new PortfolioEvaluator();
        PortfolioEvaluationSummary portfolioSummary = portfolioEvaluator.evaluate(artifacts);
        assertTrue(portfolioSummary.portfolioScorePct() > 75.0 && portfolioSummary.portfolioScorePct() <= 100.0);
        assertEquals(2, portfolioSummary.totalProjects());
        assertEquals(1, portfolioSummary.verifiedProjects());
        assertTrue(portfolioSummary.uniqueTechStacks().contains("Java 21"));
        assertTrue(portfolioSummary.uniqueTechStacks().contains("PostgreSQL"));

        PortfolioArtifact invalidArtifact = new PortfolioArtifact(
                UUID.randomUUID(), userId, "Bad", ProjectType.BACKEND_API,
                "Java", "Desc", "ftp://invalid", null, "Proof", 5, false, 0.0, Instant.now()
        );
        assertThrows(PortfolioValidationException.class, () -> portfolioEvaluator.evaluate(List.of(invalidArtifact)));

        List<UUID> blueprintQuestionIds = new ArrayList<>(questions.size());
        for (AssessmentQuestion q : questions) {
            blueprintQuestionIds.add(q.id());
        }
        AssessmentBlueprint blueprint = new AssessmentBlueprint(
                UUID.randomUUID(), "Meridian Full-Stack Readiness", "30-item blueprint",
                2700, 70.0, 30.0, 65.0, true, Instant.now(),
                blueprintQuestionIds
        );

        CompositePriCalculator calculator = new CompositePriCalculator();
        PlacementReadinessReport report = calculator.calculate(attemptId, userId, blueprint, questions, responses, artifacts);

        double expectedPri = Math.round(((report.testScorePct() * 0.70) + (report.portfolioScorePct() * 0.30)) * 100.0) / 100.0;
        assertEquals(expectedPri, report.compositePri(), 0.02);
        assertEquals(ReadinessBand.fromPri(report.compositePri()), report.readinessBand());
        assertEquals(report.compositePri() >= 65.0, report.passedBlueprintThreshold());

        // SolutionReviewFilter uses explicit Iterator across all filter modes
        SolutionReviewFilter filter = new SolutionReviewFilter();
        List<ReviewEntry> all = filter.filter(report.reviewEntries(), ReviewFilterMode.ALL, report.weakTopics());
        List<ReviewEntry> flagged = filter.filter(report.reviewEntries(), ReviewFilterMode.FLAGGED, report.weakTopics());
        List<ReviewEntry> incorrect = filter.filter(report.reviewEntries(), ReviewFilterMode.INCORRECT, report.weakTopics());
        List<ReviewEntry> weakTopics = filter.filter(report.reviewEntries(), ReviewFilterMode.WEAK_TOPICS, report.weakTopics());

        assertEquals(7, all.size());
        assertEquals(2, flagged.size());
        assertEquals(3, incorrect.size()); // Q2 wrong, Q6 0.40, Q7 0.35
        assertEquals(2, weakTopics.size()); // Q2 (OS) and Q7 (SYSTEM_DESIGN)
        for (ReviewEntry entry : weakTopics) {
            assertFalse(entry.topicDomain() == TopicDomain.DSA);
        }
    }

    private static AttemptResponse response(
            UUID attemptId,
            AssessmentQuestion q,
            UUID optionId,
            String text,
            boolean flagged
    ) {
        return new AttemptResponse(UUID.randomUUID(), attemptId, q.id(), optionId, text, 0.0, 0.0, 45, flagged);
    }

    private static List<AssessmentQuestion> buildSevenFormatSampleQuestions() throws Exception {
        UUID q1 = UUID.randomUUID();
        UUID q2 = UUID.randomUUID();
        UUID q3 = UUID.randomUUID();
        UUID q4 = UUID.randomUUID();
        UUID q5 = UUID.randomUUID();
        UUID q6 = UUID.randomUUID();
        UUID q7 = UUID.randomUUID();

        return List.of(
                new MultipleChoiceQuestion(
                        q1, TopicDomain.DSA, "Algorithms", DifficultyTier.MEDIUM, 4.0, 1.0,
                        "Binary lifting LCA complexity?", "O(log N)",
                        List.of(
                                new QuestionOption(UUID.randomUUID(), q1, "A", "O(1)", 0.0, null, false, 1),
                                new QuestionOption(UUID.randomUUID(), q1, "B", "O(log N)", 1.0, null, true, 2)
                        )
                ),
                new TrueFalseQuestion(
                        q2, TopicDomain.OPERATING_SYSTEMS, "Virtual Memory", DifficultyTier.MEDIUM, 2.4, 0.6,
                        "FIFO never suffers Belady anomaly.", "False",
                        List.of(
                                new QuestionOption(UUID.randomUUID(), q2, "TRUE", "True", 0.0, null, false, 1),
                                new QuestionOption(UUID.randomUUID(), q2, "FALSE", "False", 1.0, null, true, 2)
                        )
                ),
                new FillInBlankQuestion(
                        q3, TopicDomain.CORE_JAVA, "JDBC", DifficultyTier.MEDIUM, 4.0, 0.0,
                        "Interface preventing SQL injection?", "PreparedStatement", "Uses bound parameters."
                ),
                new LikertAgreementQuestion(
                        q4, TopicDomain.BEHAVIORAL, "Discipline", DifficultyTier.EASY, 2.5,
                        "I write reproduction tests first.", "Prevents regressions.",
                        List.of(
                                new QuestionOption(UUID.randomUUID(), q4, "4", "Agree", 0.85, "ANALYTICAL_RIGOR", false, 1),
                                new QuestionOption(UUID.randomUUID(), q4, "5", "Strongly Agree", 1.0, "ANALYTICAL_RIGOR", true, 2)
                        )
                ),
                new PersonalityTraitQuestion(
                        q5, TopicDomain.BEHAVIORAL, "Ownership", DifficultyTier.MEDIUM, 3.0,
                        "Upstream payload breaks. First instinct?", "Wrap behind adapter.",
                        List.of(
                                new QuestionOption(UUID.randomUUID(), q5, "B", "Wrap + alert", 1.0, "OWNERSHIP", true, 1),
                                new QuestionOption(UUID.randomUUID(), q5, "A", "Wait", 0.25, "OWNERSHIP", false, 2)
                        )
                ),
                new BehavioralScenarioQuestion(
                        q6, TopicDomain.BEHAVIORAL, "Team Delivery", DifficultyTier.HARD, 4.0,
                        "Teammate blocked on SQL join.", "Pair cleanly.",
                        List.of(
                                new QuestionOption(UUID.randomUUID(), q6, "B", "Polish unrelated UI", 0.40, "COLLABORATION", false, 1),
                                new QuestionOption(UUID.randomUUID(), q6, "A", "Offer pairing", 1.0, "COLLABORATION", true, 2)
                        )
                ),
                new TechStackCaseQuestion(
                        q7, TopicDomain.SYSTEM_DESIGN, "PostgreSQL, Redis", DifficultyTier.HARD, 5.0,
                        "15k concurrent submits in final 30s?", "Buffered idempotent writes.",
                        List.of(
                                new QuestionOption(UUID.randomUUID(), q7, "D", "Direct unpooled writes", 0.35, "SYSTEMS_THINKING", false, 1),
                                new QuestionOption(UUID.randomUUID(), q7, "B", "Kafka/Redis + pooled Postgres", 1.0, "SYSTEMS_THINKING", true, 2)
                        )
                )
        );
    }
}
