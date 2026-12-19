package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Candidate response to a single AssessmentQuestion within an Attempt.
 */
public final class AttemptResponse {

    private final UUID id;
    private final UUID attemptId;
    private final UUID questionId;
    private final UUID selectedOptionId;
    private final String rawTextAnswer;
    private final double earnedWeight;
    private final double maxWeight;
    private final int timeSpentSeconds;
    private final boolean flagged;

    public AttemptResponse(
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
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.attemptId = Objects.requireNonNull(attemptId, "attemptId must not be null");
        this.questionId = Objects.requireNonNull(questionId, "questionId must not be null");
        this.selectedOptionId = selectedOptionId;
        this.rawTextAnswer = rawTextAnswer;
        this.earnedWeight = earnedWeight;
        this.maxWeight = maxWeight;
        if (timeSpentSeconds < 0) {
            throw new IllegalArgumentException("timeSpentSeconds must be non-negative: " + timeSpentSeconds);
        }
        this.timeSpentSeconds = timeSpentSeconds;
        this.flagged = flagged;
    }

    public UUID id() {
        return id;
    }

    public UUID attemptId() {
        return attemptId;
    }

    public UUID questionId() {
        return questionId;
    }

    public UUID selectedOptionId() {
        return selectedOptionId;
    }

    public String rawTextAnswer() {
        return rawTextAnswer;
    }

    public double earnedWeight() {
        return earnedWeight;
    }

    public double maxWeight() {
        return maxWeight;
    }

    public int timeSpentSeconds() {
        return timeSpentSeconds;
    }

    public boolean flagged() {
        return flagged;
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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AttemptResponse)) {
            return false;
        }
        AttemptResponse that = (AttemptResponse) other;
        return Double.compare(earnedWeight, that.earnedWeight) == 0
                && Double.compare(maxWeight, that.maxWeight) == 0
                && timeSpentSeconds == that.timeSpentSeconds
                && flagged == that.flagged
                && Objects.equals(id, that.id)
                && Objects.equals(attemptId, that.attemptId)
                && Objects.equals(questionId, that.questionId)
                && Objects.equals(selectedOptionId, that.selectedOptionId)
                && Objects.equals(rawTextAnswer, that.rawTextAnswer);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, attemptId, questionId, selectedOptionId, rawTextAnswer,
                earnedWeight, maxWeight, timeSpentSeconds, flagged);
    }

    @Override
    public String toString() {
        return "AttemptResponse[id=" + id + ", questionId=" + questionId + ", earnedWeight=" + earnedWeight + "]";
    }
}
