package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;

/**
 * Rubric question profiling engineering personality traits across behavioral axes.
 */
public final class PersonalityTraitQuestion extends RubricQuestion {

    public PersonalityTraitQuestion(
            UUID id,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            String prompt,
            String explanation,
            boolean active,
            Instant createdAt,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        super(id, QuestionType.PERSONALITY_TRAIT, topicDomain, techStack, difficultyTier,
                baseWeight, prompt, explanation, active, createdAt, options);
    }

    public PersonalityTraitQuestion(
            UUID id,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            String prompt,
            String explanation,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        this(id, topicDomain, techStack, difficultyTier, baseWeight,
                prompt, explanation, true, Instant.now(), options);
    }
}
