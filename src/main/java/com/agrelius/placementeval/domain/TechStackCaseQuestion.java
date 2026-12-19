package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;

/**
 * Applied architecture and tech-stack case study question evaluated via partial option weights.
 */
public final class TechStackCaseQuestion extends RubricQuestion {

    public TechStackCaseQuestion(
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
        super(id, QuestionType.TECH_STACK_CASE, topicDomain, techStack, difficultyTier,
                baseWeight, prompt, explanation, active, createdAt, options);
    }

    public TechStackCaseQuestion(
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
