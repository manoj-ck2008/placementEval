package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;

/**
 * 5-point Agree/Disagree Likert rubric question measuring engineering habits.
 */
public final class LikertAgreementQuestion extends RubricQuestion {

    public LikertAgreementQuestion(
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
        super(id, QuestionType.LIKERT_AGREEMENT, topicDomain, techStack, difficultyTier,
                baseWeight, prompt, explanation, active, createdAt, options);
    }

    public LikertAgreementQuestion(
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
