package com.agrelius.placementeval.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.agrelius.placementeval.exceptions.AssessmentTimeExpiredException;
import com.agrelius.placementeval.exceptions.DatabaseConnectionException;
import com.agrelius.placementeval.exceptions.DuplicateAttemptException;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;
import com.agrelius.placementeval.interfaces.WeightedGradable;

class PolymorphicQuestionHierarchyTest {

    @Test
    void weightedGradableRejectsInvalidWeightsAndComputesDifficultyCeiling() {
        assertThrows(InvalidRubricWeightException.class, () -> WeightedGradable.validateWeights(0.0, 0.0));
        assertThrows(InvalidRubricWeightException.class, () -> WeightedGradable.validateWeights(-2.0, 0.5));
        assertThrows(InvalidRubricWeightException.class, () -> WeightedGradable.validateWeights(4.0, -0.5));
        assertThrows(InvalidRubricWeightException.class, () -> WeightedGradable.validateWeights(Double.NaN, 0.0));
    }

    @Test
    void multipleChoiceAndTrueFalseDispatchWithNegativeMarking() throws Exception {
        UUID q1Id = UUID.fromString("20000000-0000-4000-8000-000000000001");
        UUID optA = UUID.fromString("30000000-0000-4000-8000-000000000001");
        UUID optB = UUID.fromString("30000000-0000-4000-8000-000000000002");

        AssessmentQuestion mcq = new MultipleChoiceQuestion(
                q1Id,
                TopicDomain.DSA,
                "Java, Algorithms",
                DifficultyTier.MEDIUM,
                4.0,
                1.0,
                "Worst-case LCA query complexity?",
                "Binary lifting takes O(log N).",
                List.of(
                        new QuestionOption(optA, q1Id, "A", "O(1)", 0.0, null, false, 1),
                        new QuestionOption(optB, q1Id, "B", "O(log N)", 1.0, null, true, 2)
                )
        );

        assertEquals(5.0, mcq.maxWeightedScore(), 1e-6);
        assertEquals(1.25, mcq.weightedPenalty(), 1e-6);

        UUID attemptId = UUID.randomUUID();
        AttemptResponse correct = new AttemptResponse(UUID.randomUUID(), attemptId, q1Id, optB, null, 0.0, 0.0, 40, false);
        AttemptResponse wrong = new AttemptResponse(UUID.randomUUID(), attemptId, q1Id, optA, null, 0.0, 0.0, 40, true);
        AttemptResponse skipped = new AttemptResponse(UUID.randomUUID(), attemptId, q1Id, null, null, 0.0, 0.0, 10, false);

        assertEquals(5.0, mcq.evaluate(correct), 1e-6);
        assertEquals(-1.25, mcq.evaluate(wrong), 1e-6);
        assertEquals(0.0, mcq.evaluate(skipped), 1e-6);
        assertEquals(5.0, mcq.score(optB), 1e-6);

        UUID tfId = UUID.fromString("20000000-0000-4000-8000-000000000011");
        UUID tfTrue = UUID.fromString("30000000-0000-4000-8000-000000000037");
        UUID tfFalse = UUID.fromString("30000000-0000-4000-8000-000000000038");

        AssessmentQuestion tf = new TrueFalseQuestion(
                tfId,
                TopicDomain.OPERATING_SYSTEMS,
                "Virtual Memory",
                DifficultyTier.MEDIUM,
                3.0,
                0.75,
                "More frames never increase FIFO faults.",
                "Belady anomaly refutes this.",
                List.of(
                        new QuestionOption(tfTrue, tfId, "TRUE", "True", 0.0, null, false, 1),
                        new QuestionOption(tfFalse, tfId, "FALSE", "False", 1.0, null, true, 2)
                )
        );
        assertEquals(3.75, tf.score(tfFalse), 1e-6);
        assertEquals(-0.938, tf.score(tfTrue), 1e-3);
    }

    @Test
    void fillInBlankUsesStringNormalizerForFuzzyGrading() throws Exception {
        UUID qId = UUID.fromString("20000000-0000-4000-8000-000000000015");
        AssessmentQuestion fib = new FillInBlankQuestion(
                qId,
                TopicDomain.CORE_JAVA,
                "JDBC",
                DifficultyTier.MEDIUM,
                4.0,
                0.5,
                "Which JDBC interface prevents SQL injection?",
                "PreparedStatement",
                "PreparedStatement precompiles SQL parameters."
        );

        assertEquals(5.0, fib.score("  prepared statement  "), 1e-6);
        assertEquals(5.0, fib.score("PreparedStatement."), 1e-6);
        assertEquals(-0.625, fib.score("Statement"), 1e-6);
        assertEquals(0.0, fib.score("   "), 1e-6);
    }

    @Test
    void allFourRubricSubclassesDispatchPartialWeightsAndTraitAxes() throws Exception {
        UUID qId = UUID.fromString("20000000-0000-4000-8000-000000000032");
        UUID optLow = UUID.fromString("30000000-0000-4000-8000-000000000102");
        UUID optHigh = UUID.fromString("30000000-0000-4000-8000-000000000100");

        List<QuestionOption> options = List.of(
                new QuestionOption(optLow, qId, "D", "Direct writes", 0.35, "SYSTEMS_THINKING", false, 1),
                new QuestionOption(optHigh, qId, "B", "Idempotent buffer", 1.0, "SYSTEMS_THINKING", true, 2)
        );

        List<AssessmentQuestion> rubricQuestions = List.of(
                new LikertAgreementQuestion(UUID.randomUUID(), TopicDomain.BEHAVIORAL, "Discipline", DifficultyTier.EASY, 2.5, "Likert", "Reason", options),
                new PersonalityTraitQuestion(UUID.randomUUID(), TopicDomain.BEHAVIORAL, "Ownership", DifficultyTier.MEDIUM, 3.0, "Trait", "Reason", options),
                new BehavioralScenarioQuestion(UUID.randomUUID(), TopicDomain.BEHAVIORAL, "Incident", DifficultyTier.HARD, 4.0, "Scenario", "Reason", options),
                new TechStackCaseQuestion(qId, TopicDomain.SYSTEM_DESIGN, "Postgres, Redis", DifficultyTier.HARD, 5.0, "Case", "Reason", options)
        );

        for (AssessmentQuestion q : rubricQuestions) {
            assertTrue(q instanceof RubricQuestion);
            assertEquals(q.maxWeightedScore() * 0.35, q.score(optLow), 1e-3);
            assertEquals(q.maxWeightedScore(), q.score(optHigh), 1e-3);
        }

        TechStackCaseQuestion techCase = (TechStackCaseQuestion) rubricQuestions.get(3);
        assertEquals(2.625, techCase.score(optLow), 1e-6);
        assertEquals(7.5, techCase.score(optHigh), 1e-6);
        assertEquals(TraitAxis.SYSTEMS_THINKING, techCase.resolveTraitAxis(optLow));
    }

    @Test
    void stringNormalizerProofUrlValidatorExceptionsAndEntitiesWork() throws Exception {
        assertEquals("hello world", StringNormalizer.normalize("  Hello,   WORLD!  "));
        assertTrue(StringNormalizer.matches("  pbKdf2 with hmac sha256 ", "PBKDF2WithHmacSHA256"));
        assertTrue(StringNormalizer.matches("LIFO Stack", "Stack|LIFO Stack"));
        assertFalse(StringNormalizer.matches("Queue", "Stack"));
        assertEquals(0, StringNormalizer.compareNormalized("  Core Java ", "core java"));

        assertEquals("https://github.com/aarav-sharma/ledger-settlement",
                ProofUrlValidator.validateRepositoryUrl(" https://github.com/aarav-sharma/ledger-settlement "));
        assertTrue(ProofUrlValidator.isTrustedGitHost("https://github.com/aarav-sharma/ledger-settlement"));
        assertNull(ProofUrlValidator.validateOptionalLiveDemoUrl("   "));
        assertThrows(PortfolioValidationException.class, () -> ProofUrlValidator.validateRepositoryUrl("ftp://invalid.com/repo"));
        assertThrows(PortfolioValidationException.class, () -> ProofUrlValidator.validateRepositoryUrl("https://bad host/repo"));

        AssessmentTimeExpiredException expired = new AssessmentTimeExpiredException("Session expired", 2700, 2700);
        assertEquals(2700, expired.elapsedSeconds());
        assertEquals(2700, expired.allowedSeconds());

        DatabaseConnectionException dbEx = new DatabaseConnectionException("DB down", new RuntimeException("timeout"));
        assertEquals("timeout", dbEx.getCause().getMessage());

        DuplicateAttemptException dupEx = new DuplicateAttemptException("Attempt already submitted");
        assertTrue(dupEx instanceof RuntimeException);

        UUID userId = UUID.randomUUID();
        PortfolioArtifact artifact = new PortfolioArtifact(
                UUID.randomUUID(), userId, "Ledger Engine", ProjectType.BACKEND_API,
                "Java 21, PostgreSQL", "Double entry ledger",
                "https://github.com/aarav-sharma/ledger-settlement", null,
                "Load tested", 9, true, 88.5, Instant.now()
        );
        artifact.validate();

        AssessmentBlueprint blueprint = new AssessmentBlueprint(
                UUID.randomUUID(), "Full-Stack Readiness", "30-item blueprint",
                2700, 70.0, 30.0, 65.0, true, Instant.now(), List.of(UUID.randomUUID())
        );
        assertEquals(100.0, blueprint.testWeightPct() + blueprint.portfolioWeightPct(), 1e-6);

        UserProfile user = new UserProfile(
                userId, "aarav.sharma@meridian.edu", "CS2026-001", "Aarav Sharma",
                UserRole.CANDIDATE, "CS-2026", "Computer Science", 8.75,
                "hash", "salt", Instant.now()
        );
        assertEquals(UserRole.CANDIDATE, user.role());

        Attempt attempt = new Attempt(
                UUID.randomUUID(), userId, blueprint.id(), Instant.now(), Instant.now(),
                2320, false, 74.5, 79.75, 76.08, ReadinessBand.PLACEMENT_READY
        );
        assertTrue(attempt.isSubmitted());

        TopicMetric metric = new TopicMetric(
                UUID.randomUUID(), attempt.id(), TopicDomain.CORE_JAVA,
                16.2, 18.0, 90.0, MasteryStatus.STRENGTH
        );
        assertEquals(MasteryStatus.STRENGTH, metric.masteryStatus());

        Company company = new Company(UUID.randomUUID(), "Stripe", "TIER_1_FINTECH", "Payments", "2026 Campus", "Ledgers");
        RoleTopicCutoff cutoff = new RoleTopicCutoff(UUID.randomUUID(), UUID.randomUUID(), TopicDomain.DSA, 82.0);
        CompanyRole role = new CompanyRole(
                cutoff.roleId(), company.id(), "Payments Systems Engineer", 86.0, 8.0,
                ProjectType.BACKEND_API, "Java, PostgreSQL", "36 - 44 LPA", "SSI Lab", List.of(cutoff)
        );
        assertEquals(1, role.topicCutoffs().size());
    }
}
