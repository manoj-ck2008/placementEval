package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.DifficultyTier;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.QuestionType;
import com.agrelius.placementeval.domain.TopicDomain;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable diagnostic entry rendered in post-submission Solution Review.
 */
public record ReviewEntry(
        UUID questionId,
        QuestionType questionType,
        TopicDomain topicDomain,
        DifficultyTier difficultyTier,
        String prompt,
        String candidateAnswerDisplay,
        String optimalAnswerDisplay,
        double earnedWeight,
        double maxWeight,
        boolean correct,
        boolean flagged,
        int timeSpentSeconds,
        String explanation,
        MasteryStatus topicMasteryStatus
) {
    public ReviewEntry {
        Objects.requireNonNull(questionId, "questionId must not be null");
        Objects.requireNonNull(questionType, "questionType must not be null");
        Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        Objects.requireNonNull(difficultyTier, "difficultyTier must not be null");
        Objects.requireNonNull(prompt, "prompt must not be null");
        Objects.requireNonNull(candidateAnswerDisplay, "candidateAnswerDisplay must not be null");
        Objects.requireNonNull(optimalAnswerDisplay, "optimalAnswerDisplay must not be null");
        Objects.requireNonNull(explanation, "explanation must not be null");
        topicMasteryStatus = topicMasteryStatus != null ? topicMasteryStatus : MasteryStatus.DEVELOPING;
    }

    public ReviewEntry withTopicMasteryStatus(MasteryStatus status) {
        return new ReviewEntry(
                questionId, questionType, topicDomain, difficultyTier, prompt,
                candidateAnswerDisplay, optimalAnswerDisplay, earnedWeight, maxWeight,
                correct, flagged, timeSpentSeconds, explanation, status
        );
    }
}
