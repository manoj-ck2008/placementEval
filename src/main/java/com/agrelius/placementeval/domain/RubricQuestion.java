package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Intermediate abstract branch for rubric-scored questions supporting partial weights and trait axes.
 */
public abstract class RubricQuestion extends AssessmentQuestion {

    protected RubricQuestion(
            UUID id,
            QuestionType questionType,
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
        super(id, questionType, topicDomain, techStack, difficultyTier, baseWeight, 0.0,
                prompt, null, explanation, active, createdAt, options);
    }

    protected RubricQuestion(
            UUID id,
            QuestionType questionType,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            String prompt,
            String explanation,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        this(id, questionType, topicDomain, techStack, difficultyTier, baseWeight,
                prompt, explanation, true, Instant.now(), options);
    }

    @Override
    public double evaluate(AttemptResponse response) {
        if (response == null || response.selectedOptionId() == null) {
            return 0.0;
        }
        Optional<QuestionOption> chosen = findOption(response.selectedOptionId());
        if (chosen.isEmpty()) {
            return 0.0;
        }
        double weighted = maxWeightedScore() * chosen.get().optionWeight();
        return clampWeightedScore(WeightedGradable.roundScore(weighted));
    }

    /**
     * Resolves the TraitAxis associated with the selected rubric option, if configured.
     */
    public final Optional<TraitAxis> resolveTraitAxis(UUID selectedOptionId) {
        return findOption(selectedOptionId).flatMap(QuestionOption::resolvedTraitAxis);
    }
}
