package com.agrelius.placementeval.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import com.agrelius.placementeval.collections.QuestionNavigationStack;
import com.agrelius.placementeval.generics.Pair;
import com.agrelius.placementeval.generics.RankedBucket;
import com.agrelius.placementeval.generics.Result;

class DomainEnumsAndUtilitiesTest {

    @Test
    void richEnumsMatchSqlSeedCatalogValues() {
        assertEquals(7, QuestionType.values().length);
        assertEquals(QuestionType.FILL_IN_BLANK, QuestionType.fromCode("fill_in_blank"));
        assertTrue(QuestionType.MULTIPLE_CHOICE.isObjective());
        assertTrue(QuestionType.TRUE_FALSE.isObjective());
        assertTrue(QuestionType.FILL_IN_BLANK.isObjective());
        assertFalse(QuestionType.TECH_STACK_CASE.isObjective());
        assertTrue(QuestionType.LIKERT_AGREEMENT.isRubric());

        assertEquals(7, TopicDomain.values().length);
        assertEquals(TopicDomain.OPERATING_SYSTEMS, TopicDomain.fromCode("OPERATING_SYSTEMS"));

        assertEquals(1.0, DifficultyTier.EASY.multiplier(), 1e-6);
        assertEquals(1.25, DifficultyTier.MEDIUM.multiplier(), 1e-6);
        assertEquals(1.5, DifficultyTier.HARD.multiplier(), 1e-6);

        assertEquals(ReadinessBand.ELITE_READY, ReadinessBand.fromPri(85.0));
        assertEquals(ReadinessBand.PLACEMENT_READY, ReadinessBand.fromPri(76.08));
        assertEquals(ReadinessBand.DEVELOPING, ReadinessBand.fromPri(50.0));
        assertEquals(ReadinessBand.NEEDS_INTERVENTION, ReadinessBand.fromPri(49.99));

        assertEquals(MasteryStatus.STRENGTH, MasteryStatus.fromAccuracy(75.0));
        assertEquals(MasteryStatus.DEVELOPING, MasteryStatus.fromAccuracy(65.0));
        assertEquals(MasteryStatus.WEAKNESS, MasteryStatus.fromAccuracy(45.0));

        assertEquals(TimerUrgencyState.EMERALD, TimerUrgencyState.fromRemainingSeconds(301));
        assertEquals(TimerUrgencyState.AMBER, TimerUrgencyState.fromRemainingSeconds(300));
        assertEquals(TimerUrgencyState.AMBER, TimerUrgencyState.fromRemainingSeconds(61));
        assertEquals(TimerUrgencyState.CRIMSON, TimerUrgencyState.fromRemainingSeconds(60));
        assertEquals(TimerUrgencyState.CRIMSON, TimerUrgencyState.fromRemainingSeconds(0));

        assertEquals(6, ProjectType.values().length);
        assertEquals(ProjectType.OPEN_SOURCE_CONTRIBUTION, ProjectType.fromCode("OPEN_SOURCE_CONTRIBUTION"));
        assertEquals(UserRole.CANDIDATE, UserRole.fromCode("CANDIDATE"));
        assertEquals(UserRole.EVALUATOR, UserRole.fromCode("EVALUATOR"));
        assertEquals(5, TraitAxis.values().length);
    }

    @Test
    void resultPairAndRankedBucketOperateCleanly() {
        Result<Integer, String> ok = Result.ok(42);
        assertTrue(ok.isOk());
        assertFalse(ok.isErr());
        assertEquals(42, ok.value());
        assertEquals(84, ok.map(v -> v * 2).value());
        assertThrows(NoSuchElementException.class, ok::error);

        Result<Integer, String> err = Result.err("validation failed");
        assertTrue(err.isErr());
        assertEquals(-1, err.orElse(-1));
        assertEquals("validation failed", err.error());
        assertThrows(NoSuchElementException.class, err::value);

        Pair<String, Double> pair = Pair.of("DSA", 88.5);
        assertEquals("DSA", pair.key());
        assertEquals(88.5, pair.value(), 1e-6);

        RankedBucket<Integer> descending = RankedBucket.descending();
        descending.addAll(List.of(55, 91, 74, 83));
        assertEquals(4, descending.size());
        assertEquals(91, descending.top());
        assertEquals(List.of(91, 83), descending.topN(2));

        RankedBucket<String> natural = RankedBucket.natural();
        natural.add("Zeta");
        natural.add("Alpha");
        assertEquals(List.of("Alpha", "Zeta"), natural.sortedItems());
    }

    @Test
    void navigationStackSupportsPushPopPeekAndSafeUnderflow() {
        QuestionNavigationStack stack = new QuestionNavigationStack(2);
        assertTrue(stack.isEmpty());
        assertEquals(0, stack.size());
        assertEquals(-1, stack.peek());
        assertEquals(-1, stack.pop());
        assertEquals(-1, stack.popOrDefault(-1));

        stack.push(0);
        stack.push(3);
        stack.push(7); // triggers array resize beyond initial capacity 2
        assertEquals(3, stack.size());
        assertFalse(stack.isEmpty());
        assertEquals(7, stack.peek());
        assertEquals(7, stack.pop());
        assertEquals(3, stack.pop());
        assertEquals(0, stack.pop());
        assertTrue(stack.isEmpty());
        assertEquals(-1, stack.pop());

        stack.pushIfDistinct(4);
        stack.pushIfDistinct(4);
        assertEquals(1, stack.size());
    }
}
