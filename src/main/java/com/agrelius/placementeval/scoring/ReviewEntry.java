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
public final class ReviewEntry {

    private final UUID questionId;
    private final QuestionType questionType;
    private final TopicDomain topicDomain;
    private final DifficultyTier difficultyTier;
    private final String prompt;
    private final String candidateAnswerDisplay;
    private final String optimalAnswerDisplay;
    private final double earnedWeight;
    private final double maxWeight;
    private final boolean correct;
    private final boolean flagged;
    private final int timeSpentSeconds;
    private final String explanation;
    private final MasteryStatus topicMasteryStatus;

    public ReviewEntry(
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
        this.questionId = Objects.requireNonNull(questionId, "questionId must not be null");
        this.questionType = Objects.requireNonNull(questionType, "questionType must not be null");
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        this.difficultyTier = Objects.requireNonNull(difficultyTier, "difficultyTier must not be null");
        this.prompt = Objects.requireNonNull(prompt, "prompt must not be null");
        this.candidateAnswerDisplay = Objects.requireNonNull(candidateAnswerDisplay, "candidateAnswerDisplay must not be null");
        this.optimalAnswerDisplay = Objects.requireNonNull(optimalAnswerDisplay, "optimalAnswerDisplay must not be null");
        this.earnedWeight = earnedWeight;
        this.maxWeight = maxWeight;
        this.correct = correct;
        this.flagged = flagged;
        this.timeSpentSeconds = timeSpentSeconds;
        this.explanation = Objects.requireNonNull(explanation, "explanation must not be null");
        this.topicMasteryStatus = topicMasteryStatus != null ? topicMasteryStatus : MasteryStatus.DEVELOPING;
    }

    public UUID questionId() {
        return questionId;
    }

    public QuestionType questionType() {
        return questionType;
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public DifficultyTier difficultyTier() {
        return difficultyTier;
    }

    public String prompt() {
        return prompt;
    }

    public String candidateAnswerDisplay() {
        return candidateAnswerDisplay;
    }

    public String optimalAnswerDisplay() {
        return optimalAnswerDisplay;
    }

    public double earnedWeight() {
        return earnedWeight;
    }

    public double maxWeight() {
        return maxWeight;
    }

    public boolean correct() {
        return correct;
    }

    public boolean flagged() {
        return flagged;
    }

    public int timeSpentSeconds() {
        return timeSpentSeconds;
    }

    public String explanation() {
        return explanation;
    }

    public MasteryStatus topicMasteryStatus() {
        return topicMasteryStatus;
    }

    public ReviewEntry withTopicMasteryStatus(MasteryStatus status) {
        return new ReviewEntry(
                questionId, questionType, topicDomain, difficultyTier, prompt,
                candidateAnswerDisplay, optimalAnswerDisplay, earnedWeight, maxWeight,
                correct, flagged, timeSpentSeconds, explanation, status
        );
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ReviewEntry)) {
            return false;
        }
        ReviewEntry that = (ReviewEntry) other;
        return Double.compare(earnedWeight, that.earnedWeight) == 0
                && Double.compare(maxWeight, that.maxWeight) == 0
                && correct == that.correct
                && flagged == that.flagged
                && timeSpentSeconds == that.timeSpentSeconds
                && Objects.equals(questionId, that.questionId)
                && questionType == that.questionType
                && topicDomain == that.topicDomain
                && difficultyTier == that.difficultyTier
                && Objects.equals(prompt, that.prompt)
                && Objects.equals(candidateAnswerDisplay, that.candidateAnswerDisplay)
                && Objects.equals(optimalAnswerDisplay, that.optimalAnswerDisplay)
                && Objects.equals(explanation, that.explanation)
                && topicMasteryStatus == that.topicMasteryStatus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(questionId, questionType, topicDomain, difficultyTier, prompt,
                candidateAnswerDisplay, optimalAnswerDisplay, earnedWeight, maxWeight,
                correct, flagged, timeSpentSeconds, explanation, topicMasteryStatus);
    }

    @Override
    public String toString() {
        return "ReviewEntry[questionId=" + questionId + ", correct=" + correct + "]";
    }
}
