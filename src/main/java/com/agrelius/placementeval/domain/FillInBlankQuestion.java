package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.interfaces.WeightedGradable;

/**
 * Objective short-answer question graded via character-level StringNormalizer fuzzy matching.
 */
public final class FillInBlankQuestion extends ObjectiveQuestion {

    public FillInBlankQuestion(
            UUID id,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            double negativePenalty,
            String prompt,
            String acceptedAnswer,
            String explanation,
            boolean active,
            Instant createdAt
    ) throws InvalidRubricWeightException {
        super(id, QuestionType.FILL_IN_BLANK, topicDomain, techStack, difficultyTier,
                baseWeight, negativePenalty, prompt,
                Objects.requireNonNull(acceptedAnswer, "acceptedAnswer must not be null for FillInBlankQuestion"),
                explanation, active, createdAt, Collections.emptyList());
    }

    public FillInBlankQuestion(
            UUID id,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            double negativePenalty,
            String prompt,
            String acceptedAnswer,
            String explanation
    ) throws InvalidRubricWeightException {
        this(id, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                prompt, acceptedAnswer, explanation, true, Instant.now());
    }

    @Override
    public double evaluate(AttemptResponse response) {
        if (response == null || response.rawTextAnswer() == null || response.rawTextAnswer().isBlank()) {
            return 0.0;
        }
        if (StringNormalizer.matches(response.rawTextAnswer(), acceptedAnswer())) {
            return maxWeightedScore();
        }
        return WeightedGradable.roundScore(-weightedPenalty());
    }
}
