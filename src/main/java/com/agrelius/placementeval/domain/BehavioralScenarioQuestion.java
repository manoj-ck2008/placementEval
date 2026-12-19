package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;

/**
 * Situational judgment behavioral scenario question with partial rubric option weights.
 */
public final class BehavioralScenarioQuestion extends RubricQuestion {

    public BehavioralScenarioQuestion(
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
        super(id, QuestionType.BEHAVIORAL_SCENARIO, topicDomain, techStack, difficultyTier,
                baseWeight, prompt, explanation, active, createdAt, options);
    }

    public BehavioralScenarioQuestion(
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
