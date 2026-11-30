package com.agrelius.placementeval.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Selectable option belonging to an assessment question, carrying partial weight and optional trait axis.
 */
public record QuestionOption(
        UUID id,
        UUID questionId,
        String optionLabel,
        String optionText,
        double optionWeight,
        String traitAxis,
        boolean optimal,
        int displayOrder
) {
    public QuestionOption {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(questionId, "questionId must not be null");
        Objects.requireNonNull(optionLabel, "optionLabel must not be null");
        Objects.requireNonNull(optionText, "optionText must not be null");
        if (!Double.isFinite(optionWeight) || optionWeight < 0.0 || optionWeight > 1.0) {
            throw new IllegalArgumentException("optionWeight must be in [0.0, 1.0]: " + optionWeight);
        }
        if (displayOrder < 1) {
            throw new IllegalArgumentException("displayOrder must be >= 1: " + displayOrder);
        }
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
}
