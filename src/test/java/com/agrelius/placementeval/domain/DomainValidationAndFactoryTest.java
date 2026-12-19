package com.agrelius.placementeval.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.agrelius.placementeval.collections.QuestionNavigationStack;
import com.agrelius.placementeval.exceptions.PortfolioValidationException;
import com.agrelius.placementeval.generics.Result;

class DomainValidationAndFactoryTest {

    @Test
    void factoryCreatesAllSevenPolymorphicQuestionTypes() throws Exception {
        UUID qId = UUID.randomUUID();
        UUID optId = UUID.randomUUID();
        List<QuestionOption> opts = List.of(
                new QuestionOption(optId, qId, "A", "Optimal", 1.0, "OWNERSHIP", true, 1)
        );

        for (QuestionType type : QuestionType.values()) {
            AssessmentQuestion created = AssessmentQuestion.create(
                    qId,
                    type,
                    TopicDomain.CORE_JAVA,
                    "Java 21",
                    DifficultyTier.EASY,
                    3.0,
                    type.isObjective() ? 0.5 : 0.0,
                    "Sample prompt for " + type.code(),
                    type == QuestionType.FILL_IN_BLANK ? "PreparedStatement" : null,
                    "Sample explanation",
                    true,
                    Instant.now(),
                    type == QuestionType.FILL_IN_BLANK ? List.of() : opts
            );
            assertEquals(type, created.questionType());
            assertEquals(3.0, created.safeWeightedCeiling(), 1e-6);
            if (type == QuestionType.FILL_IN_BLANK) {
                assertEquals(3.0, created.score("preparedstatement"), 1e-6);
            } else {
                assertEquals(3.0, created.score(optId), 1e-6);
            }
        }
    }

    @Test
    void entityAndUtilityEdgeCasesEnforceInvariants() {
        assertThrows(IllegalArgumentException.class, () -> QuestionType.fromCode("UNKNOWN_TYPE"));
        assertThrows(IllegalArgumentException.class, () -> TopicDomain.fromCode("  "));

        assertThrows(IllegalArgumentException.class, () -> new QuestionNavigationStack(0));
        QuestionNavigationStack stack = new QuestionNavigationStack();
        assertThrows(IllegalArgumentException.class, () -> stack.push(-1));
        stack.push(1);
        stack.clear();
        assertTrue(stack.isEmpty());

        Result<Integer, String> ok = Result.ok(10);
        assertEquals(20, ok.flatMap(v -> Result.ok(v * 2)).value());
        assertEquals(10, ok.mapError(String::toUpperCase).value());
        Result<Integer, String> err = Result.err("bad");
        assertEquals("BAD", err.mapError(String::toUpperCase).error());
        assertEquals("bad", err.flatMap(v -> Result.ok(v * 2)).error());

        UUID uid = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> new UserProfile(
                uid, "a@b.edu", "R1", "Test", UserRole.CANDIDATE, "CS-2026", "CSE", 10.5, "h", "s", Instant.now()
        ));

        assertThrows(IllegalArgumentException.class, () -> new AssessmentBlueprint(
                UUID.randomUUID(), "BP", "Desc", 2700, 60.0, 30.0, 50.0, true, Instant.now(), List.of()
        ));

        PortfolioArtifact badRepo = new PortfolioArtifact(
                UUID.randomUUID(), uid, "Title", ProjectType.BACKEND_API,
                "Java", "Summary", "https://localhost/repo", null, "Proof", 5, false, 0.0, Instant.now()
        );
        assertThrows(PortfolioValidationException.class, badRepo::validate);

        PortfolioArtifact blankTitle = new PortfolioArtifact(
                UUID.randomUUID(), uid, "  ", ProjectType.BACKEND_API,
                "Java", "Summary", "https://github.com/u/r", "https://demo.agrelius.dev", "Proof", 5, false, 0.0, Instant.now()
        );
        assertThrows(PortfolioValidationException.class, blankTitle::validate);

        AttemptResponse resp = new AttemptResponse(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                null, "answer", 0.0, 0.0, 12, false
        );
        assertTrue(resp.isAnswered());
        assertFalse(resp.hasSelection());
        AttemptResponse updated = resp.withEvaluatedWeights(4.0, 5.0);
        assertEquals(4.0, updated.earnedWeight(), 1e-6);
        assertEquals(5.0, updated.maxWeight(), 1e-6);
    }
}
