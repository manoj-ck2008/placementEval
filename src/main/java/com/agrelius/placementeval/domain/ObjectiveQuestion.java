package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.interfaces.WeightedGradable;

/**
 * Intermediate abstract branch for objective assessment questions supporting negative marking.
 */
public abstract class ObjectiveQuestion extends AssessmentQuestion {

    protected ObjectiveQuestion(
            UUID id,
            QuestionType questionType,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            double negativePenalty,
            String prompt,
            String acceptedAnswer,
            String explanation,
            boolean active,
            Instant createdAt,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        super(id, questionType, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                prompt, acceptedAnswer, explanation, active, createdAt, options);
    }

    protected ObjectiveQuestion(
            UUID id,
            QuestionType questionType,
            TopicDomain topicDomain,
            String techStack,
            DifficultyTier difficultyTier,
            double baseWeight,
            double negativePenalty,
            String prompt,
            String acceptedAnswer,
            String explanation,
            List<QuestionOption> options
    ) throws InvalidRubricWeightException {
        this(id, questionType, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                prompt, acceptedAnswer, explanation, true, Instant.now(), options);
    }

    protected final double evaluateSelectedOption(AttemptResponse response) {
        if (response == null || response.selectedOptionId() == null) {
            return 0.0;
        }
        QuestionOption option = findOption(response.selectedOptionId());
        if (option == null) {
            return 0.0;
        }
        if (option.optimal() || option.optionWeight() > 0.0) {
            return WeightedGradable.roundScore(maxWeightedScore() * option.optionWeight());
        }
        return WeightedGradable.roundScore(-weightedPenalty());
    }
}
