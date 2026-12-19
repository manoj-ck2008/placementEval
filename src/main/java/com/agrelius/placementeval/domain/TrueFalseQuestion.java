package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;

/**
 * Objective binary True/False assessment question.
 */
public final class TrueFalseQuestion extends ObjectiveQuestion {

    public TrueFalseQuestion(
            UUID id,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            double negativePenalty,
            String prompt,
            String explanation,
            boolean active,
            Instant createdAt,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        super(id, QuestionType.TRUE_FALSE, topicDomain, techStack, difficultyTier,
                baseWeight, negativePenalty, prompt, null, explanation, active, createdAt, options);
    }

    public TrueFalseQuestion(
            UUID id,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            double negativePenalty,
            String prompt,
            String explanation,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        this(id, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                prompt, explanation, true, Instant.now(), options);
    }

    @Override
    public double evaluate(AttemptResponse response) {
        return evaluateSelectedOption(response);
    }
}
