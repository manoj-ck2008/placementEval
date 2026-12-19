package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Selectable option belonging to an assessment question, carrying partial weight and optional trait axis.
 */
public final class QuestionOption {

    private final UUID id;
    private final UUID questionId;
    private final String optionLabel;
    private final String optionText;
    private final double optionWeight;
    private final String traitAxis;
    private final boolean optimal;
    private final int displayOrder;

    public QuestionOption(
            UUID id,
            UUID questionId,
            String optionLabel,
            String optionText,
            double optionWeight,
            String traitAxis,
            boolean optimal,
            int displayOrder
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.questionId = Objects.requireNonNull(questionId, "questionId must not be null");
        this.optionLabel = Objects.requireNonNull(optionLabel, "optionLabel must not be null");
        this.optionText = Objects.requireNonNull(optionText, "optionText must not be null");
        if (!Double.isFinite(optionWeight) || optionWeight < 0.0 || optionWeight > 1.0) {
            throw new IllegalArgumentException("optionWeight must be in [0.0, 1.0]: " + optionWeight);
        }
        if (displayOrder < 1) {
            throw new IllegalArgumentException("displayOrder must be >= 1: " + displayOrder);
        }
        this.optionWeight = optionWeight;
        this.traitAxis = traitAxis;
        this.optimal = optimal;
        this.displayOrder = displayOrder;
    }

    public UUID id() {
        return id;
    }

    public UUID questionId() {
        return questionId;
    }

    public String optionLabel() {
        return optionLabel;
    }

    public String optionText() {
        return optionText;
    }

    public double optionWeight() {
        return optionWeight;
    }

    public String traitAxis() {
        return traitAxis;
    }

    public boolean optimal() {
        return optimal;
    }

    public int displayOrder() {
        return displayOrder;
    }

    /**
     * Resolves the optional behavioral/architectural trait axis for rubric options.
     */
    public Optional<TraitAxis> resolvedTraitAxis() {
        if (traitAxis == null || traitAxis.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(TraitAxis.fromCode(traitAxis));
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof QuestionOption)) {
            return false;
        }
        QuestionOption that = (QuestionOption) other;
        return Double.compare(optionWeight, that.optionWeight) == 0
                && optimal == that.optimal
                && displayOrder == that.displayOrder
                && Objects.equals(id, that.id)
                && Objects.equals(questionId, that.questionId)
                && Objects.equals(optionLabel, that.optionLabel)
                && Objects.equals(optionText, that.optionText)
                && Objects.equals(traitAxis, that.traitAxis);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, questionId, optionLabel, optionText, optionWeight, traitAxis, optimal, displayOrder);
    }

    @Override
    public String toString() {
        return "QuestionOption[id=" + id + ", optionLabel=" + optionLabel + ", optimal=" + optimal + "]";
    }
}
