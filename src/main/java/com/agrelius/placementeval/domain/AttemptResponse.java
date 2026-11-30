package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Candidate response to a single AssessmentQuestion within an Attempt.
 */
public record AttemptResponse(
        UUID id,
        UUID attemptId,
        UUID questionId,
        UUID selectedOptionId,
        String rawTextAnswer,
        double earnedWeight,
        double maxWeight,
        int timeSpentSeconds,
        boolean flagged
) {
    public AttemptResponse {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(questionId, "questionId must not be null");
        if (timeSpentSeconds < 0) {
            throw new IllegalArgumentException("timeSpentSeconds must be non-negative: " + timeSpentSeconds);
        }
    }

    public boolean hasSelection() {
        return selectedOptionId != null;
    }

    public boolean hasTextAnswer() {
        return rawTextAnswer != null && !rawTextAnswer.isBlank();
    }

    public boolean isAnswered() {
        return hasSelection() || hasTextAnswer();
    }

    public AttemptResponse withEvaluatedWeights(double earned, double max) {
        return new AttemptResponse(
                id, attemptId, questionId, selectedOptionId, rawTextAnswer,
                earned, max, timeSpentSeconds, flagged
        );
    }
}
