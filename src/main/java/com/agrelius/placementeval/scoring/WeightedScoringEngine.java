package com.agrelius.placementeval.scoring;

import com.agrelius.placementeval.domain.AssessmentQuestion;
import com.agrelius.placementeval.domain.AttemptResponse;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.domain.MasteryStatus;
import com.agrelius.placementeval.domain.QuestionOption;
import com.agrelius.placementeval.domain.RubricQuestion;
import com.agrelius.placementeval.domain.TraitAxis;
import com.agrelius.placementeval.interfaces.WeightedGradable;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Evaluates polymorphic AssessmentQuestion lists and AttemptResponses using Dynamic Method Dispatch,
 * difficulty multipliers, partial option credits, negative marking, and 5-axis trait aggregation.
 */
public final class WeightedScoringEngine {

    private static final double RUBRIC_CORRECT_THRESHOLD = 0.75;

    /**
     * Evaluates ordered questions against candidate responses for a given attempt.
     */
    public WeightedScoringResult evaluate(
            UUID attemptId,
            List<AssessmentQuestion> questions,
            List<AttemptResponse> responses
    ) throws InvalidRubricWeightException {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(questions, "questions must not be null");
        Objects.requireNonNull(responses, "responses must not be null");
        if (questions.isEmpty()) {
            throw new InvalidRubricWeightException("Cannot evaluate an assessment with zero questions.");
        }

        Map<UUID, AttemptResponse> byQuestion = new HashMap<>(responses.size() * 2);
        for (AttemptResponse response : responses) {
            byQuestion.put(response.questionId(), response);
        }
        return evaluate(attemptId, questions, byQuestion);
    }

    /**
     * Overloaded evaluation accepting pre-indexed responses by question ID.
     */
    public WeightedScoringResult evaluate(
            UUID attemptId,
            List<AssessmentQuestion> questions,
            Map<UUID, AttemptResponse> responseByQuestionId
    ) throws InvalidRubricWeightException {
        Objects.requireNonNull(attemptId, "attemptId must not be null");
        Objects.requireNonNull(questions, "questions must not be null");
        Objects.requireNonNull(responseByQuestionId, "responseByQuestionId must not be null");
        if (questions.isEmpty()) {
            throw new InvalidRubricWeightException("Cannot evaluate an assessment with zero questions.");
        }

        double totalEarned = 0.0;
        double totalMax = 0.0;
        LinkedList<AttemptResponse> evaluatedResponses = new LinkedList<>();
        LinkedList<ReviewEntry> reviewEntries = new LinkedList<>();

        HashMap<TraitAxis, Double> axisEarned = new HashMap<>();
        HashMap<TraitAxis, Double> axisMax = new HashMap<>();

        for (AssessmentQuestion question : questions) {
            question.validateRubricInvariants(question.baseWeight(), question.negativePenalty());
            AttemptResponse rawResponse = responseByQuestionId.get(question.id());
            if (rawResponse == null) {
                rawResponse = unansweredResponse(attemptId, question.id());
            }

            AttemptResponse scoredResponse = evaluateQuestion(question, rawResponse);
            evaluatedResponses.add(scoredResponse);

            totalEarned += scoredResponse.earnedWeight();
            totalMax += scoredResponse.maxWeight();

            reviewEntries.add(buildReviewEntry(question, scoredResponse));
            accumulateTraitAxis(question, scoredResponse, axisEarned, axisMax);
        }

        if (totalMax <= 0.0) {
            throw new InvalidRubricWeightException("Total maximum weighted points must be positive.");
        }

        double testScorePct = clampPercentage((totalEarned / totalMax) * 100.0);
        Map<TraitAxis, Double> traitProfile = finalizeTraitProfile(axisEarned, axisMax);

        return new WeightedScoringResult(
                WeightedGradable.roundScore(totalEarned),
                WeightedGradable.roundScore(totalMax),
                testScorePct,
                evaluatedResponses,
                reviewEntries,
                traitProfile
        );
    }

    /**
     * Overloaded single-question evaluation using polymorphic dispatch on AssessmentQuestion.
     */
    public AttemptResponse evaluateQuestion(AssessmentQuestion question, AttemptResponse response) {
        Objects.requireNonNull(question, "question must not be null");
        Objects.requireNonNull(response, "response must not be null");
        double earned = question.evaluate(response);
        double max = question.maxWeightedScore();
        return response.withEvaluatedWeights(earned, max);
    }

    private static AttemptResponse unansweredResponse(UUID attemptId, UUID questionId) {
        return new AttemptResponse(UUID.randomUUID(), attemptId, questionId, null, null, 0.0, 0.0, 0, false);
    }

    private static ReviewEntry buildReviewEntry(AssessmentQuestion question, AttemptResponse response) {
        String candidateDisplay = formatCandidateAnswer(question, response);
        String optimalDisplay = formatOptimalAnswer(question);
        boolean correct = isAnswerCorrect(question, response);
        return new ReviewEntry(
                question.id(),
                question.questionType(),
                question.topicDomain(),
                question.difficultyTier(),
                question.prompt(),
                candidateDisplay,
                optimalDisplay,
                response.earnedWeight(),
                response.maxWeight(),
                correct,
                response.flagged(),
                response.timeSpentSeconds(),
                question.explanation(),
                MasteryStatus.DEVELOPING
        );
    }

    private static String formatCandidateAnswer(AssessmentQuestion question, AttemptResponse response) {
        if (response.hasSelection()) {
            QuestionOption opt = question.findOption(response.selectedOptionId());
            if (opt != null) {
                return opt.optionLabel() + ": " + opt.optionText();
            }
        }
        if (response.hasTextAnswer()) {
            return response.rawTextAnswer().trim();
        }
        return "Unanswered";
    }

    private static String formatOptimalAnswer(AssessmentQuestion question) {
        if (question.acceptedAnswer() != null && !question.acceptedAnswer().isBlank()) {
            return question.acceptedAnswer();
        }
        QuestionOption opt = question.findOptimalOption();
        if (opt != null) {
            return opt.optionLabel() + ": " + opt.optionText();
        }
        return "N/A";
    }

    private static boolean isAnswerCorrect(AssessmentQuestion question, AttemptResponse response) {
        if (!response.isAnswered() || response.maxWeight() <= 0.0) {
            return false;
        }
        if (question.questionType().isObjective()) {
            return response.earnedWeight() >= response.maxWeight() - 0.001;
        }
        return response.earnedWeight() >= response.maxWeight() * RUBRIC_CORRECT_THRESHOLD;
    }

    private static void accumulateTraitAxis(
            AssessmentQuestion question,
            AttemptResponse response,
            HashMap<TraitAxis, Double> axisEarned,
            HashMap<TraitAxis, Double> axisMax
    ) {
        if (!(question instanceof RubricQuestion)) {
            return;
        }
        RubricQuestion rubricQuestion = (RubricQuestion) question;
        TraitAxis resolvedAxis = null;
        if (response.hasSelection()) {
            resolvedAxis = rubricQuestion.resolveTraitAxis(response.selectedOptionId());
        }
        if (resolvedAxis == null) {
            QuestionOption opt = question.findOptimalOption();
            if (opt != null) {
                resolvedAxis = opt.resolvedTraitAxis();
            }
        }
        if (resolvedAxis == null) {
            return;
        }
        TraitAxis axis = resolvedAxis;
        addAxisScore(axisEarned, axis, Math.max(0.0, response.earnedWeight()));
        addAxisScore(axisMax, axis, response.maxWeight());
    }

    private static Map<TraitAxis, Double> finalizeTraitProfile(
            HashMap<TraitAxis, Double> axisEarned,
            HashMap<TraitAxis, Double> axisMax
    ) {
        HashMap<TraitAxis, Double> profile = new HashMap<>();
        for (TraitAxis axis : TraitAxis.values()) {
            Double maxVal = axisMax.get(axis);
            double max = maxVal != null ? maxVal : 0.0;
            if (max > 0.0) {
                Double earnedVal = axisEarned.get(axis);
                double earned = earnedVal != null ? earnedVal : 0.0;
                profile.put(axis, clampPercentage((earned / max) * 100.0));
            }
        }
        return profile;
    }

    private static void addAxisScore(HashMap<TraitAxis, Double> map, TraitAxis axis, double delta) {
        Double existing = map.get(axis);
        map.put(axis, existing != null ? existing + delta : delta);
    }

    static double clampPercentage(double rawPct) {
        double clamped = Math.max(0.0, Math.min(100.0, rawPct));
        return Math.round(clamped * 100.0) / 100.0;
    }
}
