package com.agrelius.placementeval.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import com.agrelius.placementeval.exceptions.InvalidRubricWeightException;
import com.agrelius.placementeval.interfaces.WeightedGradable;

/**
 * Abstract polymorphic root of the 7 assessment question formats.
 */
public abstract class AssessmentQuestion implements WeightedGradable {

    private final UUID id;
    private final QuestionType questionType;
    private final TopicDomain topicDomain;
    private final String techStack;
    private final DifficultyTier difficultyTier;
    private final double baseWeight;
    private final double negativePenalty;
    private final String prompt;
    private final String acceptedAnswer;
    private final String explanation;
    private final boolean active;
    private final Instant createdAt;
    private final List<QuestionOption> options;

    protected AssessmentQuestion(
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
        validateRubricInvariants(baseWeight, negativePenalty);
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.questionType = Objects.requireNonNull(questionType, "questionType must not be null");
        this.topicDomain = Objects.requireNonNull(topicDomain, "topicDomain must not be null");
        this.techStack = Objects.requireNonNull(techStack, "techStack must not be null");
        this.difficultyTier = Objects.requireNonNull(difficultyTier, "difficultyTier must not be null");
        this.baseWeight = baseWeight;
        this.negativePenalty = negativePenalty;
        this.prompt = Objects.requireNonNull(prompt, "prompt must not be null");
        this.acceptedAnswer = acceptedAnswer;
        this.explanation = Objects.requireNonNull(explanation, "explanation must not be null");
        this.active = active;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.options = options != null
                ? Collections.unmodifiableList(new ArrayList<>(options))
                : Collections.emptyList();
    }

    protected AssessmentQuestion(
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

    /**
     * Final guard enforcing valid positive weights and non-negative penalties across all subclasses.
     */
    public final void validateRubricInvariants(double weight, double penalty) throws InvalidRubricWeightException {
        WeightedGradable.validateWeights(weight, penalty);
    }

    /**
     * Final invariant returning the difficulty-scaled maximum achievable score.
     */
    public final double safeWeightedCeiling() {
        return maxWeightedScore();
    }

    /**
     * Final helper applying this question's difficulty multiplier to a raw score.
     */
    public final double applyDifficultyMultiplier(double rawPoints) {
        return WeightedGradable.roundScore(rawPoints * difficultyTier.multiplier());
    }

    @Override
    public abstract double evaluate(AttemptResponse response);

    /**
     * Overloaded scoring entry point for a full AttemptResponse.
     */
    public final double score(AttemptResponse response) {
        return evaluate(response);
    }

    /**
     * Overloaded scoring entry point for option-selection answers.
     */
    public final double score(UUID selectedOptionId) {
        AttemptResponse synthetic = new AttemptResponse(
                UUID.randomUUID(), UUID.randomUUID(), id, selectedOptionId, null, 0.0, 0.0, 0, false
        );
        return evaluate(synthetic);
    }

    /**
     * Overloaded scoring entry point for text-entry answers.
     */
    public final double score(String rawTextAnswer) {
        AttemptResponse synthetic = new AttemptResponse(
                UUID.randomUUID(), UUID.randomUUID(), id, null, rawTextAnswer, 0.0, 0.0, 0, false
        );
        return evaluate(synthetic);
    }

    public final QuestionOption findOption(UUID optionId) {
        if (optionId == null) {
            return null;
        }
        for (QuestionOption option : options) {
            if (option.id().equals(optionId)) {
                return option;
            }
        }
        return null;
    }

    public final QuestionOption findOptimalOption() {
        for (QuestionOption option : options) {
            if (option.optimal()) {
                return option;
            }
        }
        return null;
    }

    /**
     * Instantiates the concrete polymorphic AssessmentQuestion subclass matching QuestionType.
     */
    public static AssessmentQuestion create(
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
        Objects.requireNonNull(questionType, "questionType must not be null");
        switch (questionType) {
            case MULTIPLE_CHOICE:
                return new MultipleChoiceQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                        prompt, explanation, active, createdAt, options);
            case TRUE_FALSE:
                return new TrueFalseQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                        prompt, explanation, active, createdAt, options);
            case FILL_IN_BLANK:
                return new FillInBlankQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight, negativePenalty,
                        prompt, acceptedAnswer, explanation, active, createdAt);
            case LIKERT_AGREEMENT:
                return new LikertAgreementQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight,
                        prompt, explanation, active, createdAt, options);
            case PERSONALITY_TRAIT:
                return new PersonalityTraitQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight,
                        prompt, explanation, active, createdAt, options);
            case BEHAVIORAL_SCENARIO:
                return new BehavioralScenarioQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight,
                        prompt, explanation, active, createdAt, options);
            case TECH_STACK_CASE:
                return new TechStackCaseQuestion(
                        id, topicDomain, techStack, difficultyTier, baseWeight,
                        prompt, explanation, active, createdAt, options);
            default:
                throw new IllegalArgumentException("Unsupported questionType: " + questionType);
        }
    }

    public UUID id() {
        return id;
    }

    public QuestionType questionType() {
        return questionType;
    }

    public TopicDomain topicDomain() {
        return topicDomain;
    }

    public String techStack() {
        return techStack;
    }

    @Override
    public DifficultyTier difficultyTier() {
        return difficultyTier;
    }

    @Override
    public double baseWeight() {
        return baseWeight;
    }

    @Override
    public double negativePenalty() {
        return negativePenalty;
    }

    public String prompt() {
        return prompt;
    }

    public String acceptedAnswer() {
        return acceptedAnswer;
    }

    public String explanation() {
        return explanation;
    }

    public boolean active() {
        return active;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public List<QuestionOption> options() {
        return options;
    }
}
